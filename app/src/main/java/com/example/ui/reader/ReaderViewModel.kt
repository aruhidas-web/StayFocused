package com.example.ui.reader

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.data.local.BlankPageEntity
import com.example.data.local.BookEntity
import com.example.data.local.HighlightEntity
import com.example.data.local.MaskEntity
import com.example.data.local.PageNoteEntity
import com.example.data.local.PenStrokeEntity
import com.example.data.local.ShapeEntity
import com.example.data.local.SnippedImageEntity
import com.example.data.local.TextNoteEntity
import com.example.data.local.WaveformEntity
import com.example.data.local.WaveformSeriesSpec
import com.example.data.local.normalizeRotationDegrees
import com.example.data.local.normalizeShapeRotationDegrees
import com.example.data.local.resolvedSeries
import com.example.data.local.rotatePointDisplayToCanonical
import com.example.data.local.withSeries
import com.example.data.pdf.PdfChapterItem
import com.example.data.pdf.PdfWordBox
import com.example.data.pdf.ReadOnlyPdfException
import com.example.data.pdf.SnappedTextRect
import com.example.data.pdf.mapSourcePageToVisualPage
import com.example.data.repository.BookSidecarRepository
import com.example.data.repository.PageRenderOutput
import com.example.ui.theme.HighlightColor
import com.example.ui.theme.PenColor
import com.example.ui.theme.PenStrokeSize
import com.example.ui.theme.ReaderThemeMode
import com.example.ui.theme.ShapeType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class ReaderToolMode {
    READ,
    HIGHLIGHT,
    MASK,
    SNIP,
    SHAPE,
    WAVEFORM,
    PEN,
    ERASER,
    TEXT,
    PIN_NOTE
}

@Immutable
data class CapturedSnippet(
    val imagePath: String,
    val imageBitmap: ImageBitmap,
    val aspectRatio: Float,
    val widthNorm: Float,
    val heightNorm: Float
)

enum class TextSizePreset(
    val key: String,
    val label: String,
    val fontSizeNorm: Float
) {
    SMALL("SMALL", "Small", 0.018f),
    MEDIUM("MEDIUM", "Medium", 0.025f),
    LARGE("LARGE", "Large", 0.034f);

    companion object {
        fun closest(norm: Float): TextSizePreset =
            entries.minByOrNull { abs(it.fontSizeNorm - norm) } ?: MEDIUM
    }
}

sealed interface PageBitmapState {
    data object Loading : PageBitmapState
    data class Ready(
        val bitmap: Bitmap,
        val imageBitmap: ImageBitmap,
        val aspectRatio: Float
    ) : PageBitmapState
    data class BlankPage(
        val blankPageId: Long,
        val aspectRatio: Float,
        val backgroundColorArgb: Int
    ) : PageBitmapState
    data class Error(val message: String, val isFileMissing: Boolean) : PageBitmapState
}

@Immutable
data class ImmutablePageAnnotations(
    val highlights: List<HighlightEntity> = emptyList(),
    val masks: List<MaskEntity> = emptyList(),
    val shapes: List<ShapeEntity> = emptyList(),
    val penStrokes: List<PenStrokeEntity> = emptyList(),
    val textNotes: List<TextNoteEntity> = emptyList(),
    val notes: List<PageNoteEntity> = emptyList(),
    val snippedImages: List<SnippedImageEntity> = emptyList(),
    val waveforms: List<WaveformEntity> = emptyList()
) {
    companion object {
        val Empty = ImmutablePageAnnotations()
    }
}

sealed interface NoteEditorTarget {
    data class NewPin(val pageIndex: Int, val x: Float, val y: Float) : NoteEditorTarget
    data class ExistingPin(val note: PageNoteEntity) : NoteEditorTarget
    data class HighlightNote(val highlight: HighlightEntity) : NoteEditorTarget
}

sealed interface TextEditorTarget {
    data class NewText(
        val pageIndex: Int,
        val x: Float,
        val y: Float,
        val snippetId: Long? = null
    ) : TextEditorTarget
    data class ExistingText(val note: TextNoteEntity) : TextEditorTarget
}

sealed interface SaveFeedback {
    data object SavedOriginal : SaveFeedback
    data class SavedAsNewCopy(val newUri: String) : SaveFeedback
    data object ReadOnlyNeedsSaveAs : SaveFeedback
    data class Failed(val message: String) : SaveFeedback
}

data class ReaderUiState(
    val book: BookEntity? = null,
    val pageCount: Int = 1,
    val initialPage: Int = 0,
    val currentPage: Int = 0,
    val rotationDegrees: Int = 0,
    val themeMode: ReaderThemeMode = ReaderThemeMode.SEPIA,
    val highlights: List<HighlightEntity> = emptyList(),
    val masks: List<MaskEntity> = emptyList(),
    val shapes: List<ShapeEntity> = emptyList(),
    val penStrokes: List<PenStrokeEntity> = emptyList(),
    val textNotes: List<TextNoteEntity> = emptyList(),
    val notes: List<PageNoteEntity> = emptyList(),
    val blankPages: List<BlankPageEntity> = emptyList(),
    val snippedImages: List<SnippedImageEntity> = emptyList(),
    val waveforms: List<WaveformEntity> = emptyList(),
    val chapters: List<PdfChapterItem> = emptyList(),
    val isChaptersLoading: Boolean = false,
    val isChaptersSheetOpen: Boolean = false,
    val toolMode: ReaderToolMode = ReaderToolMode.READ,
    val selectedHighlightColor: HighlightColor = HighlightColor.AMBER,
    val selectedShapeType: ShapeType = ShapeType.RECTANGLE,
    val selectedShapeColor: PenColor = PenColor.SIENNA,
    val selectedWaveformType: WaveformType = WaveformType.SINE,
    val waveformAmplitude: Float = 0.85f,
    val waveformCycles: Float = 2.0f,
    val waveformPhaseDegrees: Float = 0f,
    val waveformColor: PenColor = PenColor.COBALT,
    val waveformStrokeSize: PenStrokeSize = PenStrokeSize.MEDIUM,
    val waveformLineStyle: WaveformLineStyle = WaveformLineStyle.SOLID,
    val waveformShowAxes: Boolean = true,
    val activeWaveformSeriesIndex: Int = 0,
    val selectedPenColor: PenColor = PenColor.ESPRESSO,
    val selectedPenSize: PenStrokeSize = PenStrokeSize.MEDIUM,
    val isPenEraserActive: Boolean = false,
    val selectedTextColor: PenColor = PenColor.ESPRESSO,
    val selectedTextSize: TextSizePreset = TextSizePreset.MEDIUM,
    val isHudVisible: Boolean = false,
    val selectedHighlightId: Long? = null,
    val selectedMaskId: Long? = null,
    val selectedShapeId: Long? = null,
    val selectedSnippetId: Long? = null,
    val selectedWaveformId: Long? = null,
    val capturedSnippet: CapturedSnippet? = null,
    val isPlaceSnippetMode: Boolean = false,
    val noteEditorTarget: NoteEditorTarget? = null,
    val textEditorTarget: TextEditorTarget? = null,
    val isAnnotationsSheetOpen: Boolean = false,
    val isSavingPdf: Boolean = false,
    val documentMissingError: String? = null
)

private data class PageAppearanceInfo(
    val canonicalAspectRatio: Float,
    val widthPt: Float,
    val heightPt: Float,
    val backgroundColorArgb: Int
)

class ReaderViewModel(
    application: Application,
    initialBookUri: String
) : AndroidViewModel(application) {

    private val repository = BookSidecarRepository.getInstance(application)

    private val _activeUri = MutableStateFlow(initialBookUri)
    private val _currentPage = MutableStateFlow(0)
    private val _initialPage = MutableStateFlow<Int?>(null)
    private val _toolMode = MutableStateFlow(ReaderToolMode.READ)
    private val _selectedHighlightColor = MutableStateFlow(HighlightColor.AMBER)
    private val _selectedShapeType = MutableStateFlow(ShapeType.RECTANGLE)
    private val _selectedShapeColor = MutableStateFlow(PenColor.SIENNA)
    private val _selectedWaveformType = MutableStateFlow(WaveformType.SINE)
    private val _waveformAmplitude = MutableStateFlow(0.85f)
    private val _waveformCycles = MutableStateFlow(2.0f)
    private val _waveformPhaseDegrees = MutableStateFlow(0f)
    private val _waveformColor = MutableStateFlow(PenColor.COBALT)
    private val _waveformStrokeSize = MutableStateFlow(PenStrokeSize.MEDIUM)
    private val _waveformLineStyle = MutableStateFlow(WaveformLineStyle.SOLID)
    private val _waveformShowAxes = MutableStateFlow(true)
    private val _activeWaveformSeriesIndex = MutableStateFlow(0)
    private val _selectedPenColor = MutableStateFlow(PenColor.ESPRESSO)
    private val _selectedPenSize = MutableStateFlow(PenStrokeSize.MEDIUM)
    private val _selectedTextColor = MutableStateFlow(PenColor.ESPRESSO)
    private val _selectedTextSize = MutableStateFlow(TextSizePreset.MEDIUM)
    private val _isHudVisible = MutableStateFlow(false)
    private val _selectedHighlightId = MutableStateFlow<Long?>(null)
    private val _selectedMaskId = MutableStateFlow<Long?>(null)
    private val _selectedShapeId = MutableStateFlow<Long?>(null)
    private val _selectedSnippetId = MutableStateFlow<Long?>(null)
    private val _selectedWaveformId = MutableStateFlow<Long?>(null)
    private val _capturedSnippet = MutableStateFlow<CapturedSnippet?>(null)
    private val _isPlaceSnippetMode = MutableStateFlow(false)
    private val _noteEditorTarget = MutableStateFlow<NoteEditorTarget?>(null)
    private val _textEditorTarget = MutableStateFlow<TextEditorTarget?>(null)
    private val _isAnnotationsSheetOpen = MutableStateFlow(false)
    private val _isChaptersSheetOpen = MutableStateFlow(false)
    private val _chapters = MutableStateFlow<List<PdfChapterItem>>(emptyList())
    private val _isChaptersLoading = MutableStateFlow(true)
    private val _isSavingPdf = MutableStateFlow(false)
    private val _zoomScale = MutableStateFlow(1f)
    private val _documentMissingError = MutableStateFlow<String?>(null)
    private var pasteCascadeIndex = 0
    private var waveformCascadeIndex = 0

    private val pageAppearanceMeta = mutableMapOf<Int, PageAppearanceInfo>()
    private val activeRenderJobs = mutableMapOf<Int, Job>()
    private val activeWordJobs = mutableMapOf<Int, Job>()
    private var windowRenderJob: Job? = null
    private var lastWindowCenter: Int = 0
    private var lastWindowTotalPages: Int = 0
    private var lastWindowWidthPx: Int = 1080
    private var progressSaveJob: Job? = null
    private var lastSavedProgressPage: Int? = null

    private val _pageStates = MutableStateFlow<Map<Int, PageBitmapState>>(emptyMap())
    val pageStates: StateFlow<Map<Int, PageBitmapState>> = _pageStates.asStateFlow()

    private val _pageAspectRatios = MutableStateFlow<Map<Int, Float>>(emptyMap())
    val pageAspectRatios: StateFlow<Map<Int, Float>> = _pageAspectRatios.asStateFlow()

    private val _pageWords = MutableStateFlow<Map<Int, List<PdfWordBox>>>(emptyMap())
    val pageWords: StateFlow<Map<Int, List<PdfWordBox>>> = _pageWords.asStateFlow()

    val zoomScale: StateFlow<Float> = _zoomScale.asStateFlow()

    private val _jumpToPageEvent = MutableStateFlow<Int?>(null)
    val jumpToPageEvent: StateFlow<Int?> = _jumpToPageEvent.asStateFlow()

    private val _saveFeedback = MutableSharedFlow<SaveFeedback>(extraBufferCapacity = 1)
    val saveFeedback: SharedFlow<SaveFeedback> = _saveFeedback.asSharedFlow()

    private val _blankPageAddedEvent = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val blankPageAddedEvent: SharedFlow<Int> = _blankPageAddedEvent.asSharedFlow()

    private val _rotateFeedbackEvent = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val rotateFeedbackEvent: SharedFlow<Int> = _rotateFeedbackEvent.asSharedFlow()

    private val _snipFeedbackEvent = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val snipFeedbackEvent: SharedFlow<String> = _snipFeedbackEvent.asSharedFlow()

    init {
        loadChapters(initialBookUri, delayMs = 300L)
    }

    private data class WaveformConfigState(
        val type: WaveformType,
        val amplitude: Float,
        val cycles: Float,
        val phaseDegrees: Float,
        val color: PenColor,
        val strokeSize: PenStrokeSize,
        val lineStyle: WaveformLineStyle,
        val showAxes: Boolean,
        val activeSeriesIndex: Int
    )

    private data class ToolConfigState(
        val toolMode: ReaderToolMode,
        val highlightColor: HighlightColor,
        val shapeType: ShapeType,
        val shapeColor: PenColor,
        val penColor: PenColor,
        val penSize: PenStrokeSize,
        val textColor: PenColor,
        val textSize: TextSizePreset,
        val waveform: WaveformConfigState
    ) {
        val eraserActive: Boolean get() = toolMode == ReaderToolMode.ERASER
    }

    private data class UiOverlayState(
        val hudVisible: Boolean,
        val selectedHighlightId: Long?,
        val selectedMaskId: Long?,
        val selectedShapeId: Long?,
        val selectedSnippetId: Long?,
        val selectedWaveformId: Long?,
        val capturedSnippet: CapturedSnippet?,
        val isPlaceSnippetMode: Boolean,
        val noteTarget: NoteEditorTarget?,
        val textTarget: TextEditorTarget?,
        val annotationsOpen: Boolean,
        val chaptersOpen: Boolean,
        val chapters: List<PdfChapterItem>,
        val chaptersLoading: Boolean,
        val isSaving: Boolean,
        val missingError: String?
    )

    private data class AnnotationsSnapshot(
        val highlights: List<HighlightEntity>,
        val masks: List<MaskEntity>,
        val shapes: List<ShapeEntity>,
        val strokes: List<PenStrokeEntity>,
        val textNotes: List<TextNoteEntity>,
        val notes: List<PageNoteEntity>,
        val blankPages: List<BlankPageEntity>,
        val snippedImages: List<SnippedImageEntity>,
        val waveforms: List<WaveformEntity>
    )

    private val waveformConfigFlow = combine(
        _selectedWaveformType,
        _waveformAmplitude,
        _waveformCycles,
        _waveformPhaseDegrees,
        _waveformColor,
        _waveformStrokeSize,
        _waveformLineStyle,
        _waveformShowAxes,
        _activeWaveformSeriesIndex
    ) { values ->
        WaveformConfigState(
            type = values[0] as WaveformType,
            amplitude = values[1] as Float,
            cycles = values[2] as Float,
            phaseDegrees = values[3] as Float,
            color = values[4] as PenColor,
            strokeSize = values[5] as PenStrokeSize,
            lineStyle = values[6] as WaveformLineStyle,
            showAxes = values[7] as Boolean,
            activeSeriesIndex = values[8] as Int
        )
    }

    private val toolConfigFlow = combine(
        _toolMode,
        _selectedHighlightColor,
        _selectedShapeType,
        _selectedShapeColor,
        _selectedPenColor,
        _selectedPenSize,
        _selectedTextColor,
        _selectedTextSize,
        waveformConfigFlow
    ) { values ->
        ToolConfigState(
            toolMode = values[0] as ReaderToolMode,
            highlightColor = values[1] as HighlightColor,
            shapeType = values[2] as ShapeType,
            shapeColor = values[3] as PenColor,
            penColor = values[4] as PenColor,
            penSize = values[5] as PenStrokeSize,
            textColor = values[6] as PenColor,
            textSize = values[7] as TextSizePreset,
            waveform = values[8] as WaveformConfigState
        )
    }

    private val overlayFlow = combine(
        _isHudVisible,
        _selectedHighlightId,
        _selectedMaskId,
        _selectedShapeId,
        _selectedSnippetId,
        _selectedWaveformId,
        _capturedSnippet,
        _isPlaceSnippetMode,
        _noteEditorTarget,
        _textEditorTarget,
        _isAnnotationsSheetOpen,
        _isChaptersSheetOpen,
        _chapters,
        _isChaptersLoading,
        _isSavingPdf,
        _documentMissingError
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        UiOverlayState(
            hudVisible = values[0] as Boolean,
            selectedHighlightId = values[1] as Long?,
            selectedMaskId = values[2] as Long?,
            selectedShapeId = values[3] as Long?,
            selectedSnippetId = values[4] as Long?,
            selectedWaveformId = values[5] as Long?,
            capturedSnippet = values[6] as CapturedSnippet?,
            isPlaceSnippetMode = values[7] as Boolean,
            noteTarget = values[8] as NoteEditorTarget?,
            textTarget = values[9] as TextEditorTarget?,
            annotationsOpen = values[10] as Boolean,
            chaptersOpen = values[11] as Boolean,
            chapters = values[12] as List<PdfChapterItem>,
            chaptersLoading = values[13] as Boolean,
            isSaving = values[14] as Boolean,
            missingError = values[15] as String?
        )
    }

    private val annotationsFlow = combine(
        repository.observeHighlights(initialBookUri),
        repository.observeMasks(initialBookUri),
        repository.observeShapes(initialBookUri),
        repository.observePenStrokes(initialBookUri),
        repository.observeTextNotes(initialBookUri),
        repository.observeNotes(initialBookUri),
        repository.observeBlankPages(initialBookUri),
        repository.observeSnippedImages(initialBookUri),
        repository.observeWaveforms(initialBookUri)
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        AnnotationsSnapshot(
            highlights = values[0] as List<HighlightEntity>,
            masks = values[1] as List<MaskEntity>,
            shapes = values[2] as List<ShapeEntity>,
            strokes = values[3] as List<PenStrokeEntity>,
            textNotes = values[4] as List<TextNoteEntity>,
            notes = values[5] as List<PageNoteEntity>,
            blankPages = values[6] as List<BlankPageEntity>,
            snippedImages = values[7] as List<SnippedImageEntity>,
            waveforms = values[8] as List<WaveformEntity>
        )
    }

    val uiState: StateFlow<ReaderUiState> = combine(
        repository.observeBook(initialBookUri),
        annotationsFlow,
        repository.themeMode,
        toolConfigFlow,
        overlayFlow
    ) { book, annotations, themeMode, tool, overlay ->
        val safePageCount = (book?.pageCount ?: 1).coerceAtLeast(1)
        if (_initialPage.value == null && book != null) {
            val restored = book.lastReadPage.coerceIn(0, safePageCount - 1)
            _initialPage.value = restored
            _currentPage.value = restored
        }
        ReaderUiState(
            book = book,
            pageCount = safePageCount,
            initialPage = _initialPage.value ?: 0,
            currentPage = _currentPage.value.coerceIn(0, safePageCount - 1),
            rotationDegrees = normalizeRotationDegrees(book?.rotationDegrees ?: 0),
            themeMode = themeMode,
            highlights = annotations.highlights,
            masks = annotations.masks,
            shapes = annotations.shapes,
            penStrokes = annotations.strokes,
            textNotes = annotations.textNotes,
            notes = annotations.notes,
            blankPages = annotations.blankPages,
            snippedImages = annotations.snippedImages,
            waveforms = annotations.waveforms,
            chapters = overlay.chapters,
            isChaptersLoading = overlay.chaptersLoading,
            isChaptersSheetOpen = overlay.chaptersOpen,
            toolMode = tool.toolMode,
            selectedHighlightColor = tool.highlightColor,
            selectedShapeType = tool.shapeType,
            selectedShapeColor = tool.shapeColor,
            selectedWaveformType = tool.waveform.type,
            waveformAmplitude = tool.waveform.amplitude,
            waveformCycles = tool.waveform.cycles,
            waveformPhaseDegrees = tool.waveform.phaseDegrees,
            waveformColor = tool.waveform.color,
            waveformStrokeSize = tool.waveform.strokeSize,
            waveformLineStyle = tool.waveform.lineStyle,
            waveformShowAxes = tool.waveform.showAxes,
            activeWaveformSeriesIndex = tool.waveform.activeSeriesIndex,
            selectedPenColor = tool.penColor,
            selectedPenSize = tool.penSize,
            isPenEraserActive = tool.eraserActive,
            selectedTextColor = tool.textColor,
            selectedTextSize = tool.textSize,
            isHudVisible = overlay.hudVisible,
            selectedHighlightId = overlay.selectedHighlightId,
            selectedMaskId = overlay.selectedMaskId,
            selectedShapeId = overlay.selectedShapeId,
            selectedSnippetId = overlay.selectedSnippetId,
            selectedWaveformId = overlay.selectedWaveformId,
            capturedSnippet = overlay.capturedSnippet,
            isPlaceSnippetMode = overlay.isPlaceSnippetMode,
            noteEditorTarget = overlay.noteTarget,
            textEditorTarget = overlay.textTarget,
            isAnnotationsSheetOpen = overlay.annotationsOpen,
            isSavingPdf = overlay.isSaving,
            documentMissingError = overlay.missingError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ReaderUiState()
    )

    private fun loadChapters(uriString: String, delayMs: Long = 0L) {
        _isChaptersLoading.value = true
        viewModelScope.launch {
            if (delayMs > 0L) delay(delayMs)
            repository.extractChapters(uriString)
                .onSuccess { list -> _chapters.value = list }
                .onFailure { _chapters.value = emptyList() }
            _isChaptersLoading.value = false
        }
    }

    fun requestVisibleWindow(centerPage: Int, totalPages: Int, targetWidthPx: Int) {
        if (totalPages <= 0) return
        lastWindowCenter = centerPage
        lastWindowTotalPages = totalPages
        lastWindowWidthPx = targetWidthPx

        val firstIdx = (centerPage - 2).coerceAtLeast(0)
        val lastIdx = (centerPage + 3).coerceAtMost(totalPages - 1)

        // Cancel stale off-screen render jobs & word jobs so current page renders immediately
        windowRenderJob?.cancel()
        val staleIndices = activeRenderJobs.keys.filter { it !in firstIdx..lastIdx }
        staleIndices.forEach { idx ->
            activeRenderJobs.remove(idx)?.cancel()
            _pageStates.update { map ->
                if (map[idx] is PageBitmapState.Loading) map - idx else map
            }
        }
        val staleWordIndices = activeWordJobs.keys.filter { it !in firstIdx..lastIdx }
        staleWordIndices.forEach { idx ->
            activeWordJobs.remove(idx)?.cancel()
        }

        val currentState = uiState.value
        val uri = _activeUri.value
        val filterSidecar = currentState.book?.hasBakedAnnotations ?: false
        val rotation = currentState.rotationDegrees
        val blanks = currentState.blankPages
        val needsWords = _toolMode.value == ReaderToolMode.HIGHLIGHT || _toolMode.value == ReaderToolMode.MASK

        // Fast synchronous LruCache hydration (eliminates loading flicker on scroll back)
        val cachedStates = mutableMapOf<Int, PageBitmapState>()
        val cachedRatios = mutableMapOf<Int, Float>()
        val cachedWords = mutableMapOf<Int, List<PdfWordBox>>()
        for (p in firstIdx..lastIdx) {
            val existing = _pageStates.value[p]
            val alreadyReady = (existing is PageBitmapState.Ready && !existing.bitmap.isRecycled) ||
                existing is PageBitmapState.BlankPage
            if (!alreadyReady) {
                val hit = repository.getCachedRenderedPage(
                    uriString = uri,
                    pageIndex = p,
                    targetWidthPx = targetWidthPx,
                    filterSidecarAnnotations = filterSidecar,
                    rotationDegrees = rotation,
                    blanks = blanks
                )
                if (hit != null) {
                    when (hit) {
                        is PageRenderOutput.Pdf -> {
                            val rendered = hit.page
                            val canonicalAspect = rendered.widthPt / rendered.heightPt.coerceAtLeast(1f)
                            pageAppearanceMeta[p] = PageAppearanceInfo(
                                canonicalAspectRatio = canonicalAspect,
                                widthPt = rendered.widthPt,
                                heightPt = rendered.heightPt,
                                backgroundColorArgb = rendered.backgroundColorArgb
                            )
                            cachedStates[p] = PageBitmapState.Ready(
                                bitmap = rendered.bitmap,
                                imageBitmap = rendered.imageBitmap,
                                aspectRatio = rendered.aspectRatio
                            )
                            cachedRatios[p] = rendered.aspectRatio
                        }
                        is PageRenderOutput.Blank -> {
                            val bp = hit.blankPage
                            pageAppearanceMeta[p] = PageAppearanceInfo(
                                canonicalAspectRatio = bp.aspectRatio,
                                widthPt = bp.widthPt,
                                heightPt = bp.heightPt,
                                backgroundColorArgb = bp.backgroundColorArgb
                            )
                            val displayAspect = if (rotation == 90 || rotation == 270) {
                                1f / bp.aspectRatio.coerceAtLeast(0.1f)
                            } else {
                                bp.aspectRatio
                            }
                            cachedStates[p] = PageBitmapState.BlankPage(
                                blankPageId = bp.id,
                                aspectRatio = displayAspect,
                                backgroundColorArgb = bp.backgroundColorArgb
                            )
                            cachedRatios[p] = displayAspect
                        }
                    }
                }
            }
            if (!_pageWords.value.containsKey(p)) {
                repository.getCachedPageWords(uri, p, blanks)?.let { words ->
                    cachedWords[p] = words
                }
            }
        }

        if (cachedStates.isNotEmpty()) {
            _pageStates.update { map -> map + cachedStates }
        }
        if (cachedRatios.isNotEmpty()) {
            _pageAspectRatios.update { map -> map + cachedRatios }
        }
        if (cachedWords.isNotEmpty()) {
            _pageWords.update { map -> map + cachedWords }
        }

        // Bound retained page states on long PDFs so GC stays low (LruCache still holds recent bitmaps)
        if (_pageStates.value.size > 16) {
            _pageStates.update { map ->
                map.filterKeys { idx -> abs(idx - centerPage) <= 7 }
            }
        }
        if (_pageWords.value.size > 20) {
            _pageWords.update { map ->
                map.filterKeys { idx -> abs(idx - centerPage) <= 8 }
            }
        }

        // Ordered sequential render queue: visible focus pages immediately, prefetch after scroll settles
        windowRenderJob = viewModelScope.launch {
            val immediateOffsets = intArrayOf(0, 1)
            for (offset in immediateOffsets) {
                val p = centerPage + offset
                if (p in firstIdx..lastIdx) {
                    renderPageSuspend(p, targetWidthPx, filterSidecar, rotation)
                }
            }

            // Wait briefly for fling/scroll settle before prefetching surrounding pages
            delay(80L)

            val prefetchOffsets = intArrayOf(-1, 2, -2, 3)
            for (offset in prefetchOffsets) {
                val p = centerPage + offset
                if (p in firstIdx..lastIdx) {
                    renderPageSuspend(p, targetWidthPx, filterSidecar, rotation)
                }
            }

            // Extract word boxes only on-demand when in Snap-to-Text annotation modes
            if (needsWords) {
                val wordOffsets = intArrayOf(0, 1, -1)
                for (offset in wordOffsets) {
                    val p = centerPage + offset
                    if (p in firstIdx..lastIdx) {
                        requestPageWordsSuspend(p)
                    }
                }
            }
        }
    }

    private suspend fun requestPageWordsSuspend(pageIndex: Int) {
        if (_pageWords.value.containsKey(pageIndex)) return
        val uri = _activeUri.value
        repository.extractPageWords(uri, pageIndex)
            .onSuccess { words ->
                _pageWords.update { it + (pageIndex to words) }
            }
    }

    private fun triggerOnDemandWordsForVisibleWindow() {
        val centerPage = lastWindowCenter
        val totalPages = lastWindowTotalPages
        if (totalPages <= 0) return
        val firstIdx = (centerPage - 1).coerceAtLeast(0)
        val lastIdx = (centerPage + 1).coerceAtMost(totalPages - 1)
        for (p in firstIdx..lastIdx) {
            if (_pageWords.value.containsKey(p)) continue
            if (activeWordJobs[p]?.isActive == true) continue
            val uri = _activeUri.value
            val job = viewModelScope.launch {
                try {
                    repository.extractPageWords(uri, p)
                        .onSuccess { words ->
                            _pageWords.update { it + (p to words) }
                        }
                } finally {
                    activeWordJobs.remove(p)
                }
            }
            activeWordJobs[p] = job
        }
    }

    private suspend fun renderPageSuspend(
        pageIndex: Int,
        targetWidthPx: Int,
        filterSidecar: Boolean,
        rotation: Int
    ) {
        val current = _pageStates.value[pageIndex]
        if (current is PageBitmapState.Ready && !current.bitmap.isRecycled) return
        if (current is PageBitmapState.BlankPage) return

        _pageStates.update { map ->
            val existing = map[pageIndex]
            if (existing is PageBitmapState.Ready && !existing.bitmap.isRecycled) map
            else map + (pageIndex to PageBitmapState.Loading)
        }

        try {
            repository.renderPage(
                uriString = _activeUri.value,
                pageIndex = pageIndex,
                targetWidthPx = targetWidthPx,
                filterSidecarAnnotations = filterSidecar,
                rotationDegrees = rotation
            )
                .onSuccess { output ->
                    _documentMissingError.value = null
                    when (output) {
                        is PageRenderOutput.Pdf -> {
                            val rendered = output.page
                            val canonicalAspect = (rendered.widthPt / rendered.heightPt.coerceAtLeast(1f))
                            pageAppearanceMeta[pageIndex] = PageAppearanceInfo(
                                canonicalAspectRatio = canonicalAspect,
                                widthPt = rendered.widthPt,
                                heightPt = rendered.heightPt,
                                backgroundColorArgb = rendered.backgroundColorArgb
                            )
                            _pageAspectRatios.update { it + (pageIndex to rendered.aspectRatio) }
                            _pageStates.update {
                                it + (pageIndex to PageBitmapState.Ready(
                                    bitmap = rendered.bitmap,
                                    imageBitmap = rendered.imageBitmap,
                                    aspectRatio = rendered.aspectRatio
                                ))
                            }
                        }
                        is PageRenderOutput.Blank -> {
                            val bp = output.blankPage
                            pageAppearanceMeta[pageIndex] = PageAppearanceInfo(
                                canonicalAspectRatio = bp.aspectRatio,
                                widthPt = bp.widthPt,
                                heightPt = bp.heightPt,
                                backgroundColorArgb = bp.backgroundColorArgb
                            )
                            val displayAspect = if (rotation == 90 || rotation == 270) {
                                1f / bp.aspectRatio.coerceAtLeast(0.1f)
                            } else {
                                bp.aspectRatio
                            }
                            _pageAspectRatios.update { it + (pageIndex to displayAspect) }
                            _pageStates.update {
                                it + (pageIndex to PageBitmapState.BlankPage(
                                    blankPageId = bp.id,
                                    aspectRatio = displayAspect,
                                    backgroundColorArgb = bp.backgroundColorArgb
                                ))
                            }
                            _pageWords.update { it + (pageIndex to emptyList()) }
                        }
                    }
                }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    val isMissing = error is java.io.FileNotFoundException || error is SecurityException
                    if (isMissing) {
                        _documentMissingError.value =
                            error.localizedMessage ?: "PDF file is no longer accessible."
                    }
                    _pageStates.update {
                        it + (pageIndex to PageBitmapState.Error(
                            message = error.localizedMessage ?: "Unable to render page",
                            isFileMissing = isMissing
                        ))
                    }
                }
        } catch (cancel: CancellationException) {
            _pageStates.update { map ->
                if (map[pageIndex] is PageBitmapState.Loading) map - pageIndex else map
            }
            throw cancel
        }
    }

    fun onPageChanged(pageIndex: Int) {
        if (_currentPage.value == pageIndex) return
        _currentPage.value = pageIndex
        if (_selectedHighlightId.value != null) _selectedHighlightId.value = null
        if (_selectedMaskId.value != null) _selectedMaskId.value = null
        if (_selectedShapeId.value != null) _selectedShapeId.value = null
        if (_selectedSnippetId.value != null) _selectedSnippetId.value = null
        if (_selectedWaveformId.value != null) _selectedWaveformId.value = null
        progressSaveJob?.cancel()
        progressSaveJob = viewModelScope.launch {
            delay(450L)
            repository.updateReadingProgress(_activeUri.value, pageIndex)
            lastSavedProgressPage = pageIndex
        }
    }

    fun flushReadingProgress() {
        val pendingPage = _currentPage.value
        val uri = _activeUri.value
        progressSaveJob?.cancel()
        progressSaveJob = null
        if (lastSavedProgressPage != pendingPage && uri.isNotBlank()) {
            lastSavedProgressPage = pendingPage
            CoroutineScope(Dispatchers.IO).launch {
                repository.updateReadingProgress(uri, pendingPage)
            }
        }
    }

    override fun onCleared() {
        flushReadingProgress()
        super.onCleared()
    }

    fun jumpToPage(pageIndex: Int) {
        _jumpToPageEvent.value = pageIndex
        _isAnnotationsSheetOpen.value = false
        _isChaptersSheetOpen.value = false
    }

    fun jumpToChapter(sourcePageIndex: Int) {
        val visualPage = mapSourcePageToVisualPage(sourcePageIndex, uiState.value.blankPages)
            .coerceIn(0, (uiState.value.pageCount - 1).coerceAtLeast(0))
        _isChaptersSheetOpen.value = false
        _jumpToPageEvent.value = visualPage
    }

    fun consumeJumpToPageEvent() {
        _jumpToPageEvent.value = null
    }

    fun toggleHud() {
        _selectedHighlightId.value = null
        _selectedMaskId.value = null
        _selectedShapeId.value = null
        _selectedSnippetId.value = null
        _selectedWaveformId.value = null
        _isHudVisible.update { !it }
    }

    fun rotatePdfClockwise() {
        viewModelScope.launch {
            val nextRotation = repository.rotateBookClockwise(_activeUri.value)
            _selectedHighlightId.value = null
            _selectedMaskId.value = null
            _selectedShapeId.value = null
            _selectedSnippetId.value = null
            _selectedWaveformId.value = null
            _zoomScale.value = 1f
            windowRenderJob?.cancel()
            _pageAspectRatios.value = emptyMap()
            _pageStates.value = emptyMap()
            _rotateFeedbackEvent.tryEmit(nextRotation)
        }
    }

    fun zoomIn() {
        _zoomScale.update { current ->
            val snapped = (kotlin.math.round(current * 4f) / 4f) + 0.25f
            snapped.coerceIn(0.5f, 3.0f)
        }
    }

    fun zoomOut() {
        _zoomScale.update { current ->
            val snapped = (kotlin.math.round(current * 4f) / 4f) - 0.25f
            snapped.coerceIn(0.5f, 3.0f)
        }
    }

    fun setZoomScale(scale: Float) {
        val clamped = scale.coerceIn(0.5f, 3.0f)
        if (abs(_zoomScale.value - clamped) > 0.002f) {
            _zoomScale.value = clamped
        }
    }

    fun resetZoom() {
        _zoomScale.value = 1f
    }

    fun openDroppedPdf(uri: Uri, onOpened: (String) -> Unit) {
        viewModelScope.launch {
            repository.registerPickedPdf(uri)
                .onSuccess { book -> onOpened(book.uriString) }
                .onFailure { err ->
                    _saveFeedback.tryEmit(
                        SaveFeedback.Failed(err.localizedMessage ?: "Could not open dropped PDF.")
                    )
                }
        }
    }

    fun setChaptersSheetOpen(open: Boolean) {
        _isChaptersSheetOpen.value = open
    }

    fun setToolMode(mode: ReaderToolMode) {
        _toolMode.value = mode
        _selectedHighlightId.value = null
        _selectedMaskId.value = null
        if (mode != ReaderToolMode.READ) {
            _isPlaceSnippetMode.value = false
        }
        if (mode != ReaderToolMode.SHAPE) {
            _selectedShapeId.value = null
        }
        if (mode != ReaderToolMode.SNIP) {
            _selectedSnippetId.value = null
        }
        if (mode != ReaderToolMode.WAVEFORM && mode != ReaderToolMode.READ) {
            _selectedWaveformId.value = null
        }
        if (mode == ReaderToolMode.HIGHLIGHT || mode == ReaderToolMode.MASK) {
            triggerOnDemandWordsForVisibleWindow()
        }
    }

    fun selectHighlightColor(color: HighlightColor) {
        _selectedHighlightColor.value = color
    }

    fun selectShapeType(type: ShapeType) {
        _selectedShapeType.value = type
    }

    fun selectShapeColor(color: PenColor) {
        _selectedShapeColor.value = color
    }

    fun selectPenColor(color: PenColor) {
        _selectedPenColor.value = color
        if (_toolMode.value == ReaderToolMode.ERASER) {
            setToolMode(ReaderToolMode.PEN)
        }
    }

    fun selectPenSize(size: PenStrokeSize) {
        _selectedPenSize.value = size
        if (_toolMode.value == ReaderToolMode.ERASER) {
            setToolMode(ReaderToolMode.PEN)
        }
    }

    fun togglePenEraser() {
        val next = if (_toolMode.value == ReaderToolMode.ERASER) {
            ReaderToolMode.PEN
        } else {
            ReaderToolMode.ERASER
        }
        setToolMode(next)
    }

    fun selectTextColor(color: PenColor) {
        _selectedTextColor.value = color
    }

    fun selectTextSize(preset: TextSizePreset) {
        _selectedTextSize.value = preset
    }

    fun toggleThemeMode() {
        viewModelScope.launch {
            repository.toggleThemeMode()
        }
    }

    // Blank Pages
    fun addBlankPageAfterCurrent() {
        val currentIdx = _currentPage.value
        val currentMeta = pageAppearanceMeta[currentIdx] ?: pageAppearanceMeta.values.firstOrNull()
        val book = uiState.value.book
        val aspectRatio = currentMeta?.canonicalAspectRatio ?: 0.7727f
        val widthPt = currentMeta?.widthPt ?: 612f
        val heightPt = currentMeta?.heightPt ?: 792f
        val bgColorArgb = currentMeta?.backgroundColorArgb
            ?: book?.defaultPageColorArgb
            ?: Color.WHITE

        viewModelScope.launch {
            val insertedIdx = repository.insertBlankPageAfter(
                bookUri = _activeUri.value,
                currentPageIndex = currentIdx,
                aspectRatio = aspectRatio,
                widthPt = widthPt,
                heightPt = heightPt,
                backgroundColorArgb = bgColorArgb
            )
            windowRenderJob?.cancel()
            pageAppearanceMeta.clear()
            _pageAspectRatios.value = emptyMap()
            _pageStates.value = emptyMap()
            activeWordJobs.values.forEach { it.cancel() }
            activeWordJobs.clear()
            _pageWords.value = emptyMap()
            _selectedHighlightId.value = null
            _selectedShapeId.value = null
            _toolMode.value = ReaderToolMode.PEN
            _currentPage.value = insertedIdx
            _jumpToPageEvent.value = insertedIdx
            _blankPageAddedEvent.tryEmit(insertedIdx)
        }
    }

    fun removeCurrentBlankPage() {
        val currentIdx = _currentPage.value
        val target = uiState.value.blankPages.firstOrNull { it.pageIndex == currentIdx } ?: return
        viewModelScope.launch {
            repository.removeBlankPage(target)
            windowRenderJob?.cancel()
            pageAppearanceMeta.clear()
            _pageAspectRatios.value = emptyMap()
            _pageStates.value = emptyMap()
            activeWordJobs.values.forEach { it.cancel() }
            activeWordJobs.clear()
            _pageWords.value = emptyMap()
            val fallbackPage = (currentIdx - 1).coerceAtLeast(0)
            _currentPage.value = fallbackPage
            _jumpToPageEvent.value = fallbackPage
        }
    }

    // Highlights
    fun createHighlight(
        pageIndex: Int,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        snippetId: Long? = null
    ) {
        if (abs(right - left) < 0.015f || abs(bottom - top) < 0.01f) return
        viewModelScope.launch {
            val id = repository.addHighlight(
                bookUri = _activeUri.value,
                pageIndex = pageIndex,
                left = left,
                top = top,
                right = right,
                bottom = bottom,
                color = _selectedHighlightColor.value,
                snippetId = snippetId
            )
            _selectedHighlightId.value = id
            _selectedShapeId.value = null
            _selectedSnippetId.value = null
        }
    }

    fun createHighlights(pageIndex: Int, rects: List<SnappedTextRect>, snippetId: Long? = null) {
        val valid = rects.filter { abs(it.right - it.left) >= 0.004f && abs(it.bottom - it.top) >= 0.004f }
        if (valid.isEmpty()) return
        viewModelScope.launch {
            val ids = repository.addHighlights(
                bookUri = _activeUri.value,
                pageIndex = pageIndex,
                rects = valid,
                color = _selectedHighlightColor.value,
                snippetId = snippetId
            )
            _selectedHighlightId.value = ids.lastOrNull()
            _selectedMaskId.value = null
            _selectedShapeId.value = null
            _selectedSnippetId.value = null
        }
    }

    fun selectHighlight(highlightId: Long?) {
        _selectedMaskId.value = null
        _selectedShapeId.value = null
        _selectedSnippetId.value = null
        _selectedWaveformId.value = null
        _selectedHighlightId.value = if (_selectedHighlightId.value == highlightId) null else highlightId
    }

    fun recolorHighlight(highlight: HighlightEntity, color: HighlightColor) {
        viewModelScope.launch {
            repository.updateHighlightColor(highlight, color)
        }
    }

    fun deleteHighlight(highlight: HighlightEntity) {
        _selectedHighlightId.value = null
        viewModelScope.launch {
            repository.deleteHighlight(highlight)
        }
    }

    // Masks
    fun createMask(pageIndex: Int, left: Float, top: Float, right: Float, bottom: Float) {
        if (abs(right - left) < 0.02f || abs(bottom - top) < 0.012f) return
        viewModelScope.launch {
            val id = repository.addMask(
                bookUri = _activeUri.value,
                pageIndex = pageIndex,
                left = left,
                top = top,
                right = right,
                bottom = bottom
            )
            _selectedHighlightId.value = null
            _selectedShapeId.value = null
            _selectedMaskId.value = id
        }
    }

    fun createMasks(pageIndex: Int, rects: List<SnappedTextRect>) {
        val valid = rects.filter { abs(it.right - it.left) >= 0.004f && abs(it.bottom - it.top) >= 0.004f }
        if (valid.isEmpty()) return
        viewModelScope.launch {
            val ids = repository.addMasks(
                bookUri = _activeUri.value,
                pageIndex = pageIndex,
                rects = valid
            )
            _selectedHighlightId.value = null
            _selectedShapeId.value = null
            _selectedMaskId.value = ids.lastOrNull()
        }
    }

    fun toggleMaskOpacity(mask: MaskEntity) {
        viewModelScope.launch {
            repository.toggleMaskOpacity(mask)
        }
    }

    fun selectMask(maskId: Long?) {
        _selectedHighlightId.value = null
        _selectedShapeId.value = null
        _selectedSnippetId.value = null
        _selectedWaveformId.value = null
        _selectedMaskId.value = maskId
    }

    fun undoLatestMask(pageIndex: Int) {
        viewModelScope.launch {
            repository.undoLatestMask(_activeUri.value, pageIndex)
        }
    }

    fun deleteMask(mask: MaskEntity) {
        _selectedMaskId.value = null
        viewModelScope.launch {
            repository.deleteMask(mask)
        }
    }

    // Shapes
    fun createShape(
        pageIndex: Int,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float
    ) {
        if (abs(endX - startX) < 0.015f && abs(endY - startY) < 0.015f) return
        viewModelScope.launch {
            val id = repository.addShape(
                bookUri = _activeUri.value,
                pageIndex = pageIndex,
                shapeType = _selectedShapeType.value,
                startX = startX,
                startY = startY,
                endX = endX,
                endY = endY,
                color = _selectedShapeColor.value
            )
            _selectedShapeId.value = id
            _selectedHighlightId.value = null
        }
    }

    fun selectShape(shapeId: Long?) {
        _selectedHighlightId.value = null
        _selectedMaskId.value = null
        _selectedSnippetId.value = null
        _selectedWaveformId.value = null
        _selectedShapeId.value = shapeId
    }

    fun updateShapeBounds(shape: ShapeEntity, startX: Float, startY: Float, endX: Float, endY: Float) {
        viewModelScope.launch {
            repository.updateShapeBounds(shape, startX, startY, endX, endY)
        }
    }

    fun updateShapeTransform(
        shape: ShapeEntity,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        rotationDegrees: Float
    ) {
        viewModelScope.launch {
            repository.updateShapeTransform(shape, startX, startY, endX, endY, rotationDegrees)
        }
    }

    fun rotateShape(shape: ShapeEntity, deltaDegrees: Float) {
        viewModelScope.launch {
            repository.rotateShapeBy(shape, deltaDegrees)
        }
    }

    fun resetShapeRotation(shape: ShapeEntity) {
        viewModelScope.launch {
            repository.resetShapeRotation(shape)
        }
    }

    fun recolorShape(shape: ShapeEntity, color: PenColor) {
        viewModelScope.launch {
            repository.updateShapeColor(shape, color)
        }
    }

    fun changeShapeType(shape: ShapeEntity, type: ShapeType) {
        viewModelScope.launch {
            repository.updateShapeType(shape, type)
        }
    }

    fun deleteShape(shape: ShapeEntity) {
        _selectedShapeId.value = null
        viewModelScope.launch {
            repository.deleteShape(shape)
        }
    }

    // Pen Strokes
    fun createPenStroke(
        pageIndex: Int,
        points: List<Pair<Float, Float>>,
        snippetId: Long? = null
    ) {
        if (points.size < 2) return
        viewModelScope.launch {
            repository.addPenStroke(
                bookUri = _activeUri.value,
                pageIndex = pageIndex,
                points = points,
                color = _selectedPenColor.value,
                strokeWidthNorm = _selectedPenSize.value.normalizedWidth,
                snippetId = snippetId
            )
        }
    }

    fun undoLatestPenStroke(pageIndex: Int) {
        viewModelScope.launch {
            repository.undoLatestPenStroke(_activeUri.value, pageIndex)
        }
    }

    fun erasePenStroke(stroke: PenStrokeEntity) {
        viewModelScope.launch {
            repository.deletePenStroke(stroke)
        }
    }

    // PDF Snip, Paste & Transform
    fun getCachedSnippetImage(path: String): ImageBitmap? = repository.getCachedSnippetImage(path)

    suspend fun loadSnippetImage(path: String): ImageBitmap? = repository.loadSnippetImage(path)

    fun clearCapturedSnippet() {
        val previousPath = _capturedSnippet.value?.imagePath
        _capturedSnippet.value = null
        _isPlaceSnippetMode.value = false
        if (previousPath != null) {
            viewModelScope.launch {
                repository.cleanupUnreferencedSnippetFile(previousPath)
            }
        }
    }

    fun togglePlaceSnippetMode() {
        if (_capturedSnippet.value == null) {
            _isPlaceSnippetMode.value = false
            return
        }
        val next = !_isPlaceSnippetMode.value
        _isPlaceSnippetMode.value = next
        if (next) {
            _toolMode.value = ReaderToolMode.READ
            _selectedHighlightId.value = null
            _selectedMaskId.value = null
            _selectedShapeId.value = null
            _selectedSnippetId.value = null
        }
    }

    fun setPlaceSnippetMode(active: Boolean) {
        _isPlaceSnippetMode.value = active && _capturedSnippet.value != null
        if (_isPlaceSnippetMode.value) {
            _toolMode.value = ReaderToolMode.READ
            _selectedSnippetId.value = null
        }
    }

    fun captureSnippet(
        pageIndex: Int,
        normLeft: Float,
        normTop: Float,
        normRight: Float,
        normBottom: Float
    ) {
        if (abs(normRight - normLeft) < 0.025f || abs(normBottom - normTop) < 0.025f) return
        val currentState = uiState.value
        val filterSidecar = currentState.book?.hasBakedAnnotations ?: false
        val rotation = currentState.rotationDegrees
        viewModelScope.launch {
            repository.captureSnippetRegion(
                bookUri = _activeUri.value,
                visualPageIndex = pageIndex,
                normLeft = normLeft,
                normTop = normTop,
                normRight = normRight,
                normBottom = normBottom,
                filterSidecarAnnotations = filterSidecar,
                rotationDegrees = rotation
            ).onSuccess { data ->
                val previousPath = _capturedSnippet.value?.imagePath
                _capturedSnippet.value = CapturedSnippet(
                    imagePath = data.imagePath,
                    imageBitmap = data.imageBitmap,
                    aspectRatio = data.aspectRatio,
                    widthNorm = data.widthNorm,
                    heightNorm = data.heightNorm
                )
                if (previousPath != null && previousPath != data.imagePath) {
                    repository.cleanupUnreferencedSnippetFile(previousPath)
                }
                pasteCascadeIndex = 0
                _isPlaceSnippetMode.value = false
                // Immediately return to Read mode so the user can scroll smoothly to any page
                // and click Paste, press Ctrl+V, or tap Place to drop anywhere.
                _toolMode.value = ReaderToolMode.READ
                _selectedSnippetId.value = null
                _snipFeedbackEvent.tryEmit("Snippet captured — tap Paste, press Ctrl+V, or tap Place")
            }.onFailure { err ->
                _snipFeedbackEvent.tryEmit(err.localizedMessage ?: "Unable to capture region")
            }
        }
    }

    fun pasteCapturedSnippet(
        pageIndex: Int,
        displayCenterX: Float? = null,
        displayCenterY: Float? = null,
        fromTapToPlace: Boolean = false
    ) {
        val captured = _capturedSnippet.value ?: return
        val pageRotation = uiState.value.rotationDegrees
        val displayAspect = (_pageAspectRatios.value[pageIndex]
            ?: _pageAspectRatios.value[0]
            ?: 0.7727f).coerceIn(0.4f, 2.2f)

        var targetW = captured.widthNorm.coerceIn(0.16f, 0.72f)
        var targetH = (targetW * displayAspect / captured.aspectRatio).coerceIn(0.08f, 0.72f)
        if (targetH >= 0.719f) {
            targetW = (targetH * captured.aspectRatio / displayAspect).coerceIn(0.10f, 0.78f)
        }

        val halfW = targetW * 0.5f
        val halfH = targetH * 0.5f
        val minCx = (halfW + 0.015f).coerceAtMost(0.5f)
        val maxCx = (1f - halfW - 0.015f).coerceAtLeast(minCx)
        val minCy = (halfH + 0.015f).coerceAtMost(0.5f)
        val maxCy = (1f - halfH - 0.015f).coerceAtLeast(minCy)

        val baseCx = displayCenterX ?: 0.5f
        val baseCy = displayCenterY ?: 0.5f
        val stagger = if (fromTapToPlace) {
            0f
        } else {
            val idx = pasteCascadeIndex % 5
            pasteCascadeIndex++
            idx * 0.018f
        }
        val cx = (baseCx + stagger).coerceIn(minCx, maxCx)
        val cy = (baseCy + stagger).coerceIn(minCy, maxCy)

        val (canonCx, canonCy) = rotatePointDisplayToCanonical(cx, cy, pageRotation)
        val canonLeft = (canonCx - halfW).coerceIn(0.01f, 0.99f)
        val canonTop = (canonCy - halfH).coerceIn(0.01f, 0.99f)
        val canonRight = (canonCx + halfW).coerceIn(canonLeft + 0.04f, 0.99f)
        val canonBottom = (canonCy + halfH).coerceIn(canonTop + 0.04f, 0.99f)
        val canonRot = normalizeShapeRotationDegrees(-pageRotation.toFloat())

        if (fromTapToPlace) {
            _isPlaceSnippetMode.value = false
        }

        viewModelScope.launch {
            val id = repository.addSnippedImage(
                bookUri = _activeUri.value,
                pageIndex = pageIndex,
                imagePath = captured.imagePath,
                left = canonLeft,
                top = canonTop,
                right = canonRight,
                bottom = canonBottom,
                aspectRatio = captured.aspectRatio,
                rotationDegrees = canonRot,
                aspectLocked = true
            )
            _selectedHighlightId.value = null
            _selectedMaskId.value = null
            _selectedShapeId.value = null
            _selectedSnippetId.value = id
        }
    }

    fun duplicateSnippet(snippet: SnippedImageEntity) {
        val w = (snippet.right - snippet.left).coerceAtLeast(0.05f)
        val h = (snippet.bottom - snippet.top).coerceAtLeast(0.05f)
        val newLeft = (snippet.left + 0.03f).coerceIn(0.01f, (0.99f - w).coerceAtLeast(0.01f))
        val newTop = (snippet.top + 0.03f).coerceIn(0.01f, (0.99f - h).coerceAtLeast(0.01f))
        viewModelScope.launch {
            val id = repository.addSnippedImage(
                bookUri = snippet.bookUri,
                pageIndex = snippet.pageIndex,
                imagePath = snippet.imagePath,
                left = newLeft,
                top = newTop,
                right = (newLeft + w).coerceAtMost(0.99f),
                bottom = (newTop + h).coerceAtMost(0.99f),
                aspectRatio = snippet.aspectRatio,
                rotationDegrees = snippet.rotationDegrees,
                aspectLocked = snippet.aspectLocked
            )
            _selectedHighlightId.value = null
            _selectedMaskId.value = null
            _selectedShapeId.value = null
            _selectedSnippetId.value = id
        }
    }

    fun selectSnippet(snippetId: Long?) {
        _selectedHighlightId.value = null
        _selectedMaskId.value = null
        _selectedShapeId.value = null
        _selectedWaveformId.value = null
        _selectedSnippetId.value = snippetId
    }

    fun updateSnippetTransform(
        snippet: SnippedImageEntity,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        rotationDegrees: Float
    ) {
        viewModelScope.launch {
            repository.updateSnippedImageTransform(snippet, left, top, right, bottom, rotationDegrees)
        }
    }

    fun moveSnippetToPage(
        snippet: SnippedImageEntity,
        targetPageIndex: Int,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        rotationDegrees: Float
    ) {
        val safeTarget = targetPageIndex.coerceIn(0, (uiState.value.pageCount - 1).coerceAtLeast(0))
        viewModelScope.launch {
            repository.moveSnippedImageToPage(
                snippet = snippet,
                targetPageIndex = safeTarget,
                left = left,
                top = top,
                right = right,
                bottom = bottom,
                rotationDegrees = rotationDegrees
            )
            _selectedSnippetId.value = snippet.id
        }
    }

    fun nudgeSnippet(
        snippet: SnippedImageEntity,
        dxDisplay: Float,
        dyDisplay: Float
    ) {
        val (canonDx, canonDy) = computeCanonicalNudgeDelta(
            dxDisplay = dxDisplay,
            dyDisplay = dyDisplay,
            rotationDegrees = uiState.value.rotationDegrees
        )
        val clampedDx = canonDx.coerceIn(-snippet.left, 1f - snippet.right)
        val clampedDy = canonDy.coerceIn(-snippet.top, 1f - snippet.bottom)
        if (abs(clampedDx) < 0.0001f && abs(clampedDy) < 0.0001f) return
        viewModelScope.launch {
            repository.updateSnippedImageTransform(
                snippet = snippet,
                left = snippet.left + clampedDx,
                top = snippet.top + clampedDy,
                right = snippet.right + clampedDx,
                bottom = snippet.bottom + clampedDy,
                rotationDegrees = snippet.rotationDegrees
            )
        }
    }

    fun rotateSnippet(snippet: SnippedImageEntity, deltaDegrees: Float) {
        viewModelScope.launch {
            repository.rotateSnippedImageBy(snippet, deltaDegrees)
        }
    }

    fun resetSnippetRotation(snippet: SnippedImageEntity) {
        viewModelScope.launch {
            repository.resetSnippedImageRotation(snippet)
        }
    }

    fun toggleSnippetAspectLock(snippet: SnippedImageEntity) {
        viewModelScope.launch {
            repository.toggleSnippedImageAspectLock(snippet)
        }
    }

    fun deleteSnippet(snippet: SnippedImageEntity) {
        if (_selectedSnippetId.value == snippet.id) {
            _selectedSnippetId.value = null
        }
        viewModelScope.launch {
            repository.deleteSnippedImage(snippet)
        }
    }

    // Mathematical & Electrical Waveforms
    private fun currentSelectedWaveform(): WaveformEntity? {
        val id = _selectedWaveformId.value ?: return null
        return uiState.value.waveforms.firstOrNull { it.id == id }
    }

    private fun updateSelectedWaveformIfAny(transform: (WaveformEntity) -> WaveformEntity) {
        val selected = currentSelectedWaveform() ?: return
        viewModelScope.launch {
            repository.updateWaveform(transform(selected))
        }
    }

    private fun updateSelectedWaveformSeriesItem(transform: (WaveformSeriesSpec) -> WaveformSeriesSpec) {
        val selected = currentSelectedWaveform() ?: return
        val series = selected.resolvedSeries().toMutableList()
        if (series.isEmpty()) return
        val idx = _activeWaveformSeriesIndex.value.coerceIn(0, series.lastIndex)
        _activeWaveformSeriesIndex.value = idx
        series[idx] = transform(series[idx]).clamped()
        viewModelScope.launch {
            repository.updateWaveform(selected.withSeries(series))
        }
    }

    private fun syncControlsFromSeriesItem(item: WaveformSeriesSpec, showAxes: Boolean) {
        val clamped = item.clamped()
        _selectedWaveformType.value = WaveformType.fromKey(clamped.waveformType)
        _waveformAmplitude.value = clamped.amplitude
        _waveformCycles.value = clamped.cycles
        _waveformPhaseDegrees.value = clamped.phaseDegrees
        _waveformColor.value = PenColor.fromKey(clamped.colorKey)
        _waveformStrokeSize.value = PenStrokeSize.entries.minByOrNull {
            abs(it.normalizedWidth - clamped.strokeWidthNorm)
        } ?: PenStrokeSize.MEDIUM
        _waveformLineStyle.value = WaveformLineStyle.fromKey(clamped.lineStyle)
        _waveformShowAxes.value = showAxes
    }

    fun selectWaveform(waveformId: Long?) {
        _selectedHighlightId.value = null
        _selectedMaskId.value = null
        _selectedShapeId.value = null
        _selectedSnippetId.value = null
        _selectedWaveformId.value = waveformId
        _activeWaveformSeriesIndex.value = 0
        if (waveformId != null) {
            uiState.value.waveforms.firstOrNull { it.id == waveformId }?.let { wf ->
                val series = wf.resolvedSeries()
                val first = series.firstOrNull() ?: return@let
                syncControlsFromSeriesItem(first, wf.showAxes)
            }
        }
    }

    fun selectWaveformSeriesIndex(index: Int) {
        val selected = currentSelectedWaveform() ?: return
        val series = selected.resolvedSeries()
        if (series.isEmpty()) return
        val clampedIdx = index.coerceIn(0, series.lastIndex)
        _activeWaveformSeriesIndex.value = clampedIdx
        syncControlsFromSeriesItem(series[clampedIdx], selected.showAxes)
    }

    fun addWaveToSelectedAxis() {
        val selected = currentSelectedWaveform() ?: return
        val existing = selected.resolvedSeries().toMutableList()
        val usedColors = existing.mapTo(HashSet()) { it.colorKey }
        val distinctPalette = listOf(
            PenColor.COBALT,
            PenColor.CRIMSON,
            PenColor.FOREST,
            PenColor.SIENNA,
            PenColor.PLUM,
            PenColor.ESPRESSO
        )
        val nextColor = distinctPalette.firstOrNull { it.key !in usedColors }
            ?: distinctPalette[existing.size % distinctPalette.size]
        val reference = existing.lastOrNull() ?: WaveformSeriesSpec()
        val nextPhase = ((reference.phaseDegrees + 120f) % 360f).coerceIn(0f, 360f)
        val newWave = WaveformSeriesSpec(
            waveformType = reference.waveformType,
            amplitude = reference.amplitude,
            cycles = reference.cycles,
            phaseDegrees = nextPhase,
            colorKey = nextColor.key,
            strokeWidthNorm = reference.strokeWidthNorm,
            lineStyle = WaveformLineStyle.SOLID.key,
            isVisible = true
        ).clamped()
        existing.add(newWave)
        val newIndex = existing.lastIndex
        _activeWaveformSeriesIndex.value = newIndex
        syncControlsFromSeriesItem(newWave, selected.showAxes)
        viewModelScope.launch {
            repository.updateWaveform(selected.withSeries(existing))
        }
    }

    fun toggleWaveformSeriesVisibility(index: Int) {
        val selected = currentSelectedWaveform() ?: return
        val series = selected.resolvedSeries().toMutableList()
        if (index !in series.indices) return
        series[index] = series[index].copy(isVisible = !series[index].isVisible)
        viewModelScope.launch {
            repository.updateWaveform(selected.withSeries(series))
        }
    }

    fun deleteWaveformSeries(index: Int) {
        val selected = currentSelectedWaveform() ?: return
        val series = selected.resolvedSeries().toMutableList()
        if (series.size <= 1 || index !in series.indices) return
        series.removeAt(index)
        val nextIdx = _activeWaveformSeriesIndex.value.coerceIn(0, series.lastIndex)
        _activeWaveformSeriesIndex.value = nextIdx
        syncControlsFromSeriesItem(series[nextIdx], selected.showAxes)
        viewModelScope.launch {
            repository.updateWaveform(selected.withSeries(series))
        }
    }

    fun openWaveformCustomizer(waveform: WaveformEntity) {
        selectWaveform(waveform.id)
        _toolMode.value = ReaderToolMode.WAVEFORM
        _isHudVisible.value = true
    }

    fun selectWaveformType(type: WaveformType) {
        _selectedWaveformType.value = type
        updateSelectedWaveformSeriesItem { it.copy(waveformType = type.key) }
    }

    fun setWaveformAmplitude(amplitude: Float) {
        val clamped = clampWaveformAmplitudeNorm(amplitude)
        _waveformAmplitude.value = clamped
        updateSelectedWaveformSeriesItem { it.copy(amplitude = clamped) }
    }

    fun setWaveformCycles(cycles: Float) {
        val clamped = clampWaveformCycles(cycles)
        _waveformCycles.value = clamped
        updateSelectedWaveformSeriesItem { it.copy(cycles = clamped) }
    }

    fun setWaveformPhaseDegrees(phaseDegrees: Float) {
        val clamped = clampWaveformPhaseDegrees(phaseDegrees)
        _waveformPhaseDegrees.value = clamped
        updateSelectedWaveformSeriesItem { it.copy(phaseDegrees = clamped) }
    }

    fun selectWaveformColor(color: PenColor) {
        _waveformColor.value = color
        updateSelectedWaveformSeriesItem { it.copy(colorKey = color.key) }
    }

    fun selectWaveformStrokeSize(size: PenStrokeSize) {
        _waveformStrokeSize.value = size
        updateSelectedWaveformSeriesItem { it.copy(strokeWidthNorm = size.normalizedWidth) }
    }

    fun selectWaveformLineStyle(style: WaveformLineStyle) {
        _waveformLineStyle.value = style
        updateSelectedWaveformSeriesItem { it.copy(lineStyle = style.key) }
    }

    fun toggleWaveformShowAxes() {
        val next = !_waveformShowAxes.value
        _waveformShowAxes.value = next
        updateSelectedWaveformIfAny { it.copy(showAxes = next) }
    }

    fun placeWaveformAt(
        pageIndex: Int,
        displayCenterX: Float? = null,
        displayCenterY: Float? = null
    ) {
        val pageRotation = uiState.value.rotationDegrees
        val targetW = 0.62f
        val targetH = 0.22f
        val halfW = targetW * 0.5f
        val halfH = targetH * 0.5f
        val stagger = (waveformCascadeIndex % 4) * 0.02f
        waveformCascadeIndex++
        val cx = ((displayCenterX ?: 0.5f) + stagger).coerceIn(halfW + 0.02f, 1f - halfW - 0.02f)
        val cy = ((displayCenterY ?: 0.5f) + stagger).coerceIn(halfH + 0.02f, 1f - halfH - 0.02f)

        val (canonCx, canonCy) = rotatePointDisplayToCanonical(cx, cy, pageRotation)
        val canonLeft = (canonCx - halfW).coerceIn(0.02f, 0.98f)
        val canonTop = (canonCy - halfH).coerceIn(0.02f, 0.98f)
        val canonRight = (canonCx + halfW).coerceIn(canonLeft + 0.12f, 0.98f)
        val canonBottom = (canonCy + halfH).coerceIn(canonTop + 0.08f, 0.98f)
        val canonRot = normalizeShapeRotationDegrees(-pageRotation.toFloat())

        viewModelScope.launch {
            val id = repository.addWaveform(
                bookUri = _activeUri.value,
                pageIndex = pageIndex,
                waveformType = _selectedWaveformType.value,
                left = canonLeft,
                top = canonTop,
                right = canonRight,
                bottom = canonBottom,
                amplitude = _waveformAmplitude.value,
                cycles = _waveformCycles.value,
                phaseDegrees = _waveformPhaseDegrees.value,
                color = _waveformColor.value,
                strokeWidthNorm = _waveformStrokeSize.value.normalizedWidth,
                lineStyle = _waveformLineStyle.value,
                showAxes = _waveformShowAxes.value,
                rotationDegrees = canonRot
            )
            _selectedHighlightId.value = null
            _selectedMaskId.value = null
            _selectedShapeId.value = null
            _selectedSnippetId.value = null
            _activeWaveformSeriesIndex.value = 0
            _selectedWaveformId.value = id
        }
    }

    fun createWaveformInRect(
        pageIndex: Int,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float
    ) {
        if (abs(right - left) < 0.06f || abs(bottom - top) < 0.035f) return
        val pageRotation = uiState.value.rotationDegrees
        val canonRot = normalizeShapeRotationDegrees(-pageRotation.toFloat())
        viewModelScope.launch {
            val id = repository.addWaveform(
                bookUri = _activeUri.value,
                pageIndex = pageIndex,
                waveformType = _selectedWaveformType.value,
                left = left,
                top = top,
                right = right,
                bottom = bottom,
                amplitude = _waveformAmplitude.value,
                cycles = _waveformCycles.value,
                phaseDegrees = _waveformPhaseDegrees.value,
                color = _waveformColor.value,
                strokeWidthNorm = _waveformStrokeSize.value.normalizedWidth,
                lineStyle = _waveformLineStyle.value,
                showAxes = _waveformShowAxes.value,
                rotationDegrees = canonRot
            )
            _selectedHighlightId.value = null
            _selectedMaskId.value = null
            _selectedShapeId.value = null
            _selectedSnippetId.value = null
            _activeWaveformSeriesIndex.value = 0
            _selectedWaveformId.value = id
        }
    }

    fun updateWaveformTransform(
        waveform: WaveformEntity,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        rotationDegrees: Float
    ) {
        viewModelScope.launch {
            repository.updateWaveformTransform(waveform, left, top, right, bottom, rotationDegrees)
        }
    }

    fun rotateWaveform(waveform: WaveformEntity, deltaDegrees: Float) {
        viewModelScope.launch {
            repository.rotateWaveformBy(waveform, deltaDegrees)
        }
    }

    fun resetWaveformRotation(waveform: WaveformEntity) {
        viewModelScope.launch {
            repository.resetWaveformRotation(waveform)
        }
    }

    fun bringWaveformToFront(waveform: WaveformEntity) {
        viewModelScope.launch {
            repository.bringWaveformToFront(waveform)
        }
    }

    fun sendWaveformToBack(waveform: WaveformEntity) {
        viewModelScope.launch {
            repository.sendWaveformToBack(waveform)
        }
    }

    fun nudgeWaveform(
        waveform: WaveformEntity,
        dxDisplay: Float,
        dyDisplay: Float
    ) {
        val (canonDx, canonDy) = computeCanonicalNudgeDelta(
            dxDisplay = dxDisplay,
            dyDisplay = dyDisplay,
            rotationDegrees = uiState.value.rotationDegrees
        )
        val clampedDx = canonDx.coerceIn(-waveform.left, 1f - waveform.right)
        val clampedDy = canonDy.coerceIn(-waveform.top, 1f - waveform.bottom)
        if (abs(clampedDx) < 0.0001f && abs(clampedDy) < 0.0001f) return
        viewModelScope.launch {
            repository.updateWaveformTransform(
                waveform = waveform,
                left = waveform.left + clampedDx,
                top = waveform.top + clampedDy,
                right = waveform.right + clampedDx,
                bottom = waveform.bottom + clampedDy,
                rotationDegrees = waveform.rotationDegrees
            )
        }
    }

    fun duplicateWaveform(waveform: WaveformEntity) {
        val w = (waveform.right - waveform.left).coerceAtLeast(0.08f)
        val h = (waveform.bottom - waveform.top).coerceAtLeast(0.05f)
        val newLeft = (waveform.left + 0.03f).coerceIn(0.01f, (0.99f - w).coerceAtLeast(0.01f))
        val newTop = (waveform.top + 0.03f).coerceIn(0.01f, (0.99f - h).coerceAtLeast(0.01f))
        viewModelScope.launch {
            val id = repository.addWaveform(
                bookUri = waveform.bookUri,
                pageIndex = waveform.pageIndex,
                waveformType = WaveformType.fromKey(waveform.waveformType),
                left = newLeft,
                top = newTop,
                right = (newLeft + w).coerceAtMost(0.99f),
                bottom = (newTop + h).coerceAtMost(0.99f),
                amplitude = waveform.amplitude,
                cycles = waveform.cycles,
                phaseDegrees = waveform.phaseDegrees,
                color = PenColor.fromKey(waveform.colorKey),
                strokeWidthNorm = waveform.strokeWidthNorm,
                lineStyle = WaveformLineStyle.fromKey(waveform.lineStyle),
                showAxes = waveform.showAxes,
                rotationDegrees = waveform.rotationDegrees,
                series = waveform.resolvedSeries()
            )
            selectWaveform(id)
        }
    }

    fun deleteWaveform(waveform: WaveformEntity) {
        if (_selectedWaveformId.value == waveform.id) {
            _selectedWaveformId.value = null
            _activeWaveformSeriesIndex.value = 0
        }
        viewModelScope.launch {
            repository.deleteWaveform(waveform)
        }
    }

    // Inline Text Notes
    fun openNewTextEditor(pageIndex: Int, x: Float, y: Float, snippetId: Long? = null) {
        _selectedHighlightId.value = null
        _selectedMaskId.value = null
        _selectedShapeId.value = null
        _selectedSnippetId.value = null
        _selectedWaveformId.value = null
        _textEditorTarget.value = TextEditorTarget.NewText(pageIndex, x, y, snippetId)
    }

    fun openExistingTextEditor(note: TextNoteEntity) {
        _selectedHighlightId.value = null
        _selectedMaskId.value = null
        _selectedShapeId.value = null
        _selectedSnippetId.value = null
        _textEditorTarget.value = TextEditorTarget.ExistingText(note)
    }

    fun dismissTextEditor() {
        _textEditorTarget.value = null
    }

    fun saveTextFromEditor(text: String, color: PenColor, sizePreset: TextSizePreset) {
        val target = _textEditorTarget.value ?: return
        _textEditorTarget.value = null
        _selectedTextColor.value = color
        _selectedTextSize.value = sizePreset
        val trimmed = text.trim()
        viewModelScope.launch {
            when (target) {
                is TextEditorTarget.NewText -> {
                    if (trimmed.isNotEmpty()) {
                        repository.addTextNote(
                            bookUri = _activeUri.value,
                            pageIndex = target.pageIndex,
                            x = target.x,
                            y = target.y,
                            text = trimmed,
                            color = color,
                            fontSizeNorm = sizePreset.fontSizeNorm,
                            snippetId = target.snippetId
                        )
                    }
                }
                is TextEditorTarget.ExistingText -> {
                    if (trimmed.isEmpty()) {
                        repository.deleteTextNote(target.note)
                    } else {
                        repository.updateTextNote(
                            note = target.note,
                            text = trimmed,
                            color = color,
                            fontSizeNorm = sizePreset.fontSizeNorm
                        )
                    }
                }
            }
        }
    }

    fun deleteTextFromEditor() {
        val target = _textEditorTarget.value ?: return
        _textEditorTarget.value = null
        if (target is TextEditorTarget.ExistingText) {
            viewModelScope.launch {
                repository.deleteTextNote(target.note)
            }
        }
    }

    fun moveTextNote(note: TextNoteEntity, x: Float, y: Float) {
        viewModelScope.launch {
            repository.moveTextNote(note, x, y)
        }
    }

    // Pinned Notes
    fun openHighlightNoteEditor(highlight: HighlightEntity) {
        _selectedHighlightId.value = null
        _selectedSnippetId.value = null
        _noteEditorTarget.value = NoteEditorTarget.HighlightNote(highlight)
    }

    fun openNewPinNoteEditor(pageIndex: Int, x: Float, y: Float) {
        _selectedHighlightId.value = null
        _selectedShapeId.value = null
        _selectedSnippetId.value = null
        _noteEditorTarget.value = NoteEditorTarget.NewPin(pageIndex, x, y)
    }

    fun openExistingPinNoteEditor(note: PageNoteEntity) {
        _selectedHighlightId.value = null
        _selectedShapeId.value = null
        _selectedSnippetId.value = null
        _noteEditorTarget.value = NoteEditorTarget.ExistingPin(note)
    }

    fun dismissNoteEditor() {
        _noteEditorTarget.value = null
    }

    fun saveNoteFromEditor(text: String) {
        val target = _noteEditorTarget.value ?: return
        _noteEditorTarget.value = null
        val trimmed = text.trim()
        viewModelScope.launch {
            when (target) {
                is NoteEditorTarget.NewPin -> {
                    if (trimmed.isNotEmpty()) {
                        repository.addPageNote(
                            bookUri = _activeUri.value,
                            pageIndex = target.pageIndex,
                            x = target.x,
                            y = target.y,
                            text = trimmed
                        )
                    }
                }
                is NoteEditorTarget.ExistingPin -> {
                    if (trimmed.isEmpty()) {
                        repository.deletePageNote(target.note)
                    } else {
                        repository.updatePageNote(target.note, trimmed)
                    }
                }
                is NoteEditorTarget.HighlightNote -> {
                    repository.updateHighlightNote(target.highlight, trimmed)
                }
            }
        }
    }

    fun deleteNoteFromEditor() {
        val target = _noteEditorTarget.value ?: return
        _noteEditorTarget.value = null
        viewModelScope.launch {
            when (target) {
                is NoteEditorTarget.ExistingPin -> repository.deletePageNote(target.note)
                is NoteEditorTarget.HighlightNote -> repository.updateHighlightNote(target.highlight, "")
                is NoteEditorTarget.NewPin -> Unit
            }
        }
    }

    fun setAnnotationsSheetOpen(open: Boolean) {
        _isAnnotationsSheetOpen.value = open
    }

    // Save (overwrite original) & Save As (new copy)
    fun saveChangesToOriginal() {
        if (_isSavingPdf.value) return
        _isSavingPdf.value = true
        viewModelScope.launch {
            repository.saveChangesToOriginalPdf(_activeUri.value)
                .onSuccess {
                    windowRenderJob?.cancel()
                    pageAppearanceMeta.clear()
                    _pageAspectRatios.value = emptyMap()
                    _pageStates.value = emptyMap()
                    activeWordJobs.values.forEach { it.cancel() }
                    activeWordJobs.clear()
                    _pageWords.value = emptyMap()
                    _saveFeedback.tryEmit(SaveFeedback.SavedOriginal)
                }
                .onFailure { err ->
                    if (err is ReadOnlyPdfException ||
                        err is SecurityException ||
                        err is UnsupportedOperationException
                    ) {
                        _saveFeedback.tryEmit(SaveFeedback.ReadOnlyNeedsSaveAs)
                    } else {
                        _saveFeedback.tryEmit(
                            SaveFeedback.Failed(err.localizedMessage ?: "Failed to save PDF")
                        )
                    }
                }
            _isSavingPdf.value = false
        }
    }

    fun saveAsNewCopy(destUri: Uri) {
        if (_isSavingPdf.value) return
        _isSavingPdf.value = true
        viewModelScope.launch {
            repository.saveAsNewPdfCopy(_activeUri.value, destUri)
                .onSuccess { newUri ->
                    _saveFeedback.tryEmit(SaveFeedback.SavedAsNewCopy(newUri))
                }
                .onFailure { err ->
                    _saveFeedback.tryEmit(
                        SaveFeedback.Failed(err.localizedMessage ?: "Failed to save copy")
                    )
                }
            _isSavingPdf.value = false
        }
    }

    fun relinkMissingPdf(newUri: Uri, onRelinked: (String) -> Unit) {
        viewModelScope.launch {
            repository.relinkBookUri(_activeUri.value, newUri)
                .onSuccess { updatedUri ->
                    _activeUri.value = updatedUri
                    _documentMissingError.value = null
                    windowRenderJob?.cancel()
                    pageAppearanceMeta.clear()
                    _pageAspectRatios.value = emptyMap()
                    _pageStates.value = emptyMap()
                    activeWordJobs.values.forEach { it.cancel() }
                    activeWordJobs.clear()
                    _pageWords.value = emptyMap()
                    loadChapters(updatedUri)
                    onRelinked(updatedUri)
                }
                .onFailure { err ->
                    _documentMissingError.value = err.localizedMessage ?: "Unable to read the selected PDF."
                }
        }
    }

    class Factory(
        private val application: Application,
        private val bookUri: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(
            modelClass: Class<T>,
            extras: CreationExtras
        ): T {
            return ReaderViewModel(application, bookUri) as T
        }
    }
}

internal fun computeCanonicalNudgeDelta(
    dxDisplay: Float,
    dyDisplay: Float,
    rotationDegrees: Int
): Pair<Float, Float> {
    val p0 = rotatePointDisplayToCanonical(0.5f, 0.5f, rotationDegrees)
    val p1 = rotatePointDisplayToCanonical(0.5f + dxDisplay, 0.5f + dyDisplay, rotationDegrees)
    return (p1.first - p0.first) to (p1.second - p0.second)
}
