package com.example.ui.reader

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.snap
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoFixNormal
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.BorderColor
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.ChromeReaderMode
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.State
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.HighlightEntity
import com.example.data.local.MaskEntity
import com.example.data.local.PageNoteEntity
import com.example.data.local.PenStrokeEntity
import com.example.data.local.ShapeEntity
import com.example.data.local.SnippedImageEntity
import com.example.data.local.TextNoteEntity
import com.example.data.local.WaveformEntity
import com.example.data.local.resolvedSeries
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import com.example.R
import com.example.data.local.normalizeShapeRotationDegrees
import com.example.data.local.rotatePointDisplayToCanonical
import com.example.data.local.scrollOrientationForRotation
import com.example.data.pdf.PdfWordBox
import com.example.data.pdf.SnappedTextRect
import com.example.data.pdf.buildEditedPdfFilename
import com.example.ui.common.PdfDropTargetContainer
import com.example.ui.theme.HighlightColor
import com.example.ui.theme.LocalBookReaderColors
import com.example.ui.theme.PenColor
import com.example.ui.theme.PenStrokeSize
import com.example.ui.theme.ReaderThemeMode
import com.example.ui.theme.ShapeType
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun ReaderScreen(
    viewModel: ReaderViewModel,
    onNavigateBack: () -> Unit,
    onOpenDroppedBook: (String) -> Unit = {},
    onRelinkedUri: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val jumpToPageEvent by viewModel.jumpToPageEvent.collectAsStateWithLifecycle()
    val palette = LocalBookReaderColors.current

    val view = LocalView.current
    val context = LocalContext.current
    val activity = context as? Activity
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val relinkLauncher = rememberLauncherForActivityResult(
        contract = remember(uiState.book?.uriString) { com.example.ui.common.OpenPersistablePdf(uiState.book?.uriString) }
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.relinkMissingPdf(uri, onRelinkedUri)
        }
    }

    val saveAsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { destUri: Uri? ->
        if (destUri != null) {
            viewModel.saveAsNewCopy(destUri)
        }
    }

    val launchSaveAs: () -> Unit = {
        if (!uiState.isSavingPdf) {
            saveAsLauncher.launch(buildEditedPdfFilename(uiState.book?.title))
        }
    }

    val savedOriginalMsg = stringResource(R.string.save_success_original)
    val savedCopyMsg = stringResource(R.string.save_success_copy)
    val readOnlyMsg = stringResource(R.string.save_readonly_fallback)
    val blankPageAddedMsg = stringResource(R.string.blank_page_added)

    LaunchedEffect(Unit) {
        viewModel.saveFeedback.collect { feedback ->
            when (feedback) {
                SaveFeedback.SavedOriginal -> {
                    snackbarHostState.showSnackbar(savedOriginalMsg)
                }
                is SaveFeedback.SavedAsNewCopy -> {
                    snackbarHostState.showSnackbar(savedCopyMsg)
                }
                SaveFeedback.ReadOnlyNeedsSaveAs -> {
                    // Automatically open Save As picker when direct overwrite is unavailable, with a brief notice
                    launchSaveAs()
                    snackbarHostState.showSnackbar(
                        message = readOnlyMsg,
                        duration = SnackbarDuration.Short
                    )
                }
                is SaveFeedback.Failed -> {
                    snackbarHostState.showSnackbar(feedback.message)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.blankPageAddedEvent.collect {
            snackbarHostState.showSnackbar(blankPageAddedMsg)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.rotateFeedbackEvent.collect { deg ->
            snackbarHostState.showSnackbar(context.getString(R.string.rotate_feedback, deg))
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snipFeedbackEvent.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Immersive fullscreen system bars control
    DisposableEffect(uiState.isHudVisible, uiState.themeMode, activity) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            val lightBars = uiState.themeMode == ReaderThemeMode.SEPIA
            controller.isAppearanceLightStatusBars = lightBars
            controller.isAppearanceLightNavigationBars = lightBars

            if (uiState.isHudVisible) {
                controller.show(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            val w = activity?.window ?: return@onDispose
            val controller = WindowCompat.getInsetsController(w, view)
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    BackHandler(
        enabled = uiState.isAnnotationsSheetOpen ||
            uiState.isChaptersSheetOpen ||
            uiState.noteEditorTarget != null ||
            uiState.textEditorTarget != null ||
            uiState.isPlaceSnippetMode ||
            uiState.selectedHighlightId != null ||
            uiState.selectedMaskId != null ||
            uiState.selectedShapeId != null ||
            uiState.selectedSnippetId != null ||
            uiState.selectedWaveformId != null
    ) {
        when {
            uiState.textEditorTarget != null -> viewModel.dismissTextEditor()
            uiState.noteEditorTarget != null -> viewModel.dismissNoteEditor()
            uiState.isChaptersSheetOpen -> viewModel.setChaptersSheetOpen(false)
            uiState.isAnnotationsSheetOpen -> viewModel.setAnnotationsSheetOpen(false)
            uiState.isPlaceSnippetMode -> viewModel.setPlaceSnippetMode(false)
            uiState.selectedHighlightId != null -> viewModel.selectHighlight(null)
            uiState.selectedMaskId != null -> viewModel.selectMask(null)
            uiState.selectedShapeId != null -> viewModel.selectShape(null)
            uiState.selectedSnippetId != null -> viewModel.selectSnippet(null)
            uiState.selectedWaveformId != null -> viewModel.selectWaveform(null)
        }
    }

    val totalPages = uiState.pageCount.coerceAtLeast(1)
    val scrollOrientation = remember(uiState.rotationDegrees) {
        scrollOrientationForRotation(uiState.rotationDegrees)
    }
    var anchorPage by remember { mutableIntStateOf(uiState.initialPage.coerceIn(0, totalPages - 1)) }
    val listState = remember(scrollOrientation.isHorizontal, scrollOrientation.reverseLayout) {
        LazyListState(firstVisibleItemIndex = anchorPage.coerceIn(0, totalPages - 1))
    }

    val currentVisiblePageState = remember(listState, totalPages) {
        derivedStateOf {
            val info = listState.layoutInfo
            val items = info.visibleItemsInfo
            val candidate = if (items.isEmpty()) {
                listState.firstVisibleItemIndex
            } else {
                val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2
                items.minByOrNull { item ->
                    abs((item.offset + item.size / 2) - viewportCenter)
                }?.index ?: listState.firstVisibleItemIndex
            }
            candidate.coerceIn(0, totalPages - 1)
        }
    }

    var restoredInitialPage by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.book?.uriString, uiState.initialPage, totalPages) {
        if (!restoredInitialPage && uiState.book != null) {
            restoredInitialPage = true
            val target = uiState.initialPage.coerceIn(0, totalPages - 1)
            anchorPage = target
            if (listState.firstVisibleItemIndex != target) {
                listState.scrollToItem(target)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.flushReadingProgress()
        }
    }

    LaunchedEffect(currentVisiblePageState) {
        snapshotFlow { currentVisiblePageState.value }
            .distinctUntilChanged()
            .collect { page ->
                anchorPage = page
                viewModel.onPageChanged(page)
            }
    }

    LaunchedEffect(jumpToPageEvent, listState) {
        val target = jumpToPageEvent ?: return@LaunchedEffect
        val clamped = target.coerceIn(0, totalPages - 1)
        anchorPage = clamped
        listState.animateScrollToItem(clamped)
        viewModel.consumeJumpToPageEvent()
    }

    var isPageZoomed by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.rotationDegrees) {
        isPageZoomed = false
        viewModel.resetZoom()
    }
    LaunchedEffect(viewModel.zoomScale) {
        viewModel.zoomScale
            .map { it > 1.02f }
            .distinctUntilChanged()
            .collect { zoomed -> isPageZoomed = zoomed }
    }

    val pageAnnotationsMap = remember(
        uiState.highlights,
        uiState.masks,
        uiState.shapes,
        uiState.penStrokes,
        uiState.textNotes,
        uiState.notes,
        uiState.snippedImages,
        uiState.waveforms
    ) {
        val hMap = uiState.highlights.groupBy { it.pageIndex }
        val mMap = uiState.masks.groupBy { it.pageIndex }
        val sMap = uiState.shapes.groupBy { it.pageIndex }
        val pMap = uiState.penStrokes.groupBy { it.pageIndex }
        val tMap = uiState.textNotes.groupBy { it.pageIndex }
        val nMap = uiState.notes.groupBy { it.pageIndex }
        val snMap = uiState.snippedImages.groupBy { it.pageIndex }
        val wfMap = uiState.waveforms.groupBy { it.pageIndex }
        val allPages = buildSet {
            addAll(hMap.keys)
            addAll(mMap.keys)
            addAll(sMap.keys)
            addAll(pMap.keys)
            addAll(tMap.keys)
            addAll(nMap.keys)
            addAll(snMap.keys)
            addAll(wfMap.keys)
        }
        allPages.associateWith { idx ->
            ImmutablePageAnnotations(
                highlights = hMap[idx].orEmpty(),
                masks = mMap[idx].orEmpty(),
                shapes = sMap[idx].orEmpty(),
                penStrokes = pMap[idx].orEmpty(),
                textNotes = tMap[idx].orEmpty(),
                notes = nMap[idx].orEmpty(),
                snippedImages = snMap[idx].orEmpty(),
                waveforms = wfMap[idx].orEmpty()
            )
        }
    }
    val blankPageIndexSet = remember(uiState.blankPages) { uiState.blankPages.mapTo(HashSet()) { it.pageIndex } }
    val invalidDropMsg = stringResource(R.string.drop_pdf_invalid)
    val rootFocusRequester = remember { FocusRequester() }
    var isWaveformInputFocused by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        runCatching { rootFocusRequester.requestFocus() }
    }
    LaunchedEffect(uiState.selectedSnippetId, uiState.selectedWaveformId, uiState.capturedSnippet != null) {
        if (uiState.textEditorTarget == null && uiState.noteEditorTarget == null && !isWaveformInputFocused) {
            runCatching { rootFocusRequester.requestFocus() }
        }
    }

    var viewportBoundsInWindow by remember { mutableStateOf(Rect.Zero) }

    fun pasteAtViewportCenter() {
        if (uiState.capturedSnippet == null) return
        val info = listState.layoutInfo
        val target = computeViewportCenterPasteTarget(
            visibleItems = info.visibleItemsInfo.map {
                VisiblePageSlotMetrics(index = it.index, offset = it.offset, size = it.size)
            },
            viewportStartOffset = info.viewportStartOffset,
            viewportEndOffset = info.viewportEndOffset,
            fallbackPageIndex = currentVisiblePageState.value,
            isHorizontal = scrollOrientation.isHorizontal,
            reverseLayout = scrollOrientation.reverseLayout
        )
        viewModel.pasteCapturedSnippet(
            pageIndex = target.pageIndex,
            displayCenterX = target.displayCenterX,
            displayCenterY = target.displayCenterY,
            fromTapToPlace = false
        )
    }

    fun placeWaveformAtViewportCenter() {
        val info = listState.layoutInfo
        val target = computeViewportCenterPasteTarget(
            visibleItems = info.visibleItemsInfo.map {
                VisiblePageSlotMetrics(index = it.index, offset = it.offset, size = it.size)
            },
            viewportStartOffset = info.viewportStartOffset,
            viewportEndOffset = info.viewportEndOffset,
            fallbackPageIndex = currentVisiblePageState.value,
            isHorizontal = scrollOrientation.isHorizontal,
            reverseLayout = scrollOrientation.reverseLayout
        )
        viewModel.placeWaveformAt(
            pageIndex = target.pageIndex,
            displayCenterX = target.displayCenterX,
            displayCenterY = target.displayCenterY
        )
    }

    fun autoScrollWorkspaceForDraggedPage(draggedPageIndex: Int, rawListDelta: Float): Float {
        if (abs(rawListDelta) < 0.05f) return 0f
        val info = listState.layoutInfo
        val draggedItem = info.visibleItemsInfo.firstOrNull { it.index == draggedPageIndex } ?: return 0f
        // Keep at least 28px of the dragged page inside the viewport so LazyList never recycles it mid-drag
        val minKeepVisiblePx = 28f
        val clampedDelta = if (rawListDelta > 0f) {
            val maxForward = ((draggedItem.offset + draggedItem.size) - (info.viewportStartOffset + minKeepVisiblePx))
                .coerceAtLeast(0f)
            rawListDelta.coerceAtMost(maxForward)
        } else {
            val maxBackward = ((info.viewportEndOffset - minKeepVisiblePx) - draggedItem.offset)
                .coerceAtLeast(0f)
            rawListDelta.coerceAtLeast(-maxBackward)
        }
        if (abs(clampedDelta) < 0.05f) return 0f
        return listState.dispatchRawDelta(clampedDelta)
    }

    fun handleSnippetDroppedAtWindowPos(
        canonicalSnippet: SnippedImageEntity,
        dispLeft: Float,
        dispTop: Float,
        dispRight: Float,
        dispBottom: Float,
        dispRotationDegrees: Float,
        dropWindowX: Float,
        dropWindowY: Float
    ): Boolean {
        val vp = viewportBoundsInWindow
        if (vp.width <= 1f || vp.height <= 1f) return false
        val info = listState.layoutInfo
        if (info.visibleItemsInfo.isEmpty()) return false

        val dropViewportPx = if (scrollOrientation.isHorizontal) {
            if (scrollOrientation.reverseLayout) vp.right - dropWindowX else dropWindowX - vp.left
        } else {
            if (scrollOrientation.reverseLayout) vp.bottom - dropWindowY else dropWindowY - vp.top
        }
        val mainAxisPos = dropViewportPx + info.viewportStartOffset
        val landingItem = info.visibleItemsInfo.firstOrNull { item ->
            mainAxisPos >= item.offset && mainAxisPos <= item.offset + item.size
        } ?: return false

        if (landingItem.index == canonicalSnippet.pageIndex) return false

        val spanW = (dispRight - dispLeft).coerceIn(0.04f, 0.98f)
        val spanH = (dispBottom - dispTop).coerceIn(0.04f, 0.98f)
        val rawFrac = ((mainAxisPos - landingItem.offset) / landingItem.size.coerceAtLeast(1).toFloat())
            .coerceIn(0.04f, 0.96f)
        val orientedFrac = if (scrollOrientation.reverseLayout) 1f - rawFrac else rawFrac

        val landDispCx = if (scrollOrientation.isHorizontal) {
            orientedFrac.coerceIn(spanW * 0.5f, (1f - spanW * 0.5f).coerceAtLeast(spanW * 0.5f))
        } else {
            ((dispLeft + dispRight) * 0.5f).coerceIn(spanW * 0.5f, (1f - spanW * 0.5f).coerceAtLeast(spanW * 0.5f))
        }
        val landDispCy = if (scrollOrientation.isHorizontal) {
            ((dispTop + dispBottom) * 0.5f).coerceIn(spanH * 0.5f, (1f - spanH * 0.5f).coerceAtLeast(spanH * 0.5f))
        } else {
            orientedFrac.coerceIn(spanH * 0.5f, (1f - spanH * 0.5f).coerceAtLeast(spanH * 0.5f))
        }

        val (canonCx, canonCy) = rotatePointDisplayToCanonical(landDispCx, landDispCy, uiState.rotationDegrees)
        val halfW = spanW * 0.5f
        val halfH = spanH * 0.5f
        val canonRot = normalizeShapeRotationDegrees(dispRotationDegrees - uiState.rotationDegrees.toFloat())
        viewModel.moveSnippetToPage(
            snippet = canonicalSnippet,
            targetPageIndex = landingItem.index,
            left = (canonCx - halfW).coerceIn(0f, 1f),
            top = (canonCy - halfH).coerceIn(0f, 1f),
            right = (canonCx + halfW).coerceIn(0f, 1f),
            bottom = (canonCy + halfH).coerceIn(0f, 1f),
            rotationDegrees = canonRot
        )
        return true
    }

    val hasSelectedTransformItem =
        uiState.selectedShapeId != null ||
            uiState.selectedSnippetId != null ||
            uiState.selectedWaveformId != null
    val readerScrollEnabled =
        (uiState.toolMode == ReaderToolMode.READ || uiState.isPlaceSnippetMode) &&
            !isPageZoomed &&
            !hasSelectedTransformItem

    PdfDropTargetContainer(
        onPdfDropped = { droppedUri ->
            viewModel.openDroppedPdf(droppedUri, onOpenDroppedBook)
        },
        onInvalidDrop = {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(invalidDropMsg)
            }
        },
        modifier = Modifier.fillMaxSize()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.canvas)
                .onGloballyPositioned { coords ->
                    viewportBoundsInWindow = coords.boundsInWindow()
                }
                .pointerInput(readerScrollEnabled, isPageZoomed, scrollOrientation) {
                    if (!readerScrollEnabled && !isPageZoomed) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Final)
                                if (event.type == PointerEventType.Scroll) {
                                    val scrollDelta = event.changes.fold(Offset.Zero) { acc, c -> acc + c.scrollDelta }
                                    val primaryDelta = if (scrollOrientation.isHorizontal) {
                                        if (abs(scrollDelta.x) > 0.01f) scrollDelta.x else scrollDelta.y
                                    } else {
                                        scrollDelta.y
                                    }
                                    if (abs(primaryDelta) > 0.001f) {
                                        val pxStep = 64.dp.toPx()
                                        val rawDelta = primaryDelta * pxStep * if (scrollOrientation.reverseLayout) -1f else 1f
                                        listState.dispatchRawDelta(rawDelta)
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            }
                        }
                    }
                }
                .focusRequester(rootFocusRequester)
                .focusable()
                .onPreviewKeyEvent { ev ->
                    if (ev.type != KeyEventType.KeyDown ||
                        uiState.textEditorTarget != null ||
                        uiState.noteEditorTarget != null
                    ) {
                        return@onPreviewKeyEvent false
                    }
                    // Global file-save shortcuts (work even when waveform numeric fields have focus)
                    if ((ev.isCtrlPressed || ev.isMetaPressed) && ev.key == Key.S) {
                        if (!uiState.isSavingPdf) {
                            if (ev.isShiftPressed) {
                                launchSaveAs()
                            } else {
                                viewModel.saveChangesToOriginal()
                            }
                        }
                        return@onPreviewKeyEvent true
                    }
                    if (isWaveformInputFocused) {
                        return@onPreviewKeyEvent false
                    }
                    when {
                        // Ctrl+V / Cmd+V -> Smart paste into the center of the currently visible viewport
                        (ev.isCtrlPressed || ev.isMetaPressed) && ev.key == Key.V && uiState.capturedSnippet != null -> {
                            pasteAtViewportCenter()
                            true
                        }
                        // Escape cancels Place mode or clears snippet selection
                        ev.key == Key.Escape && uiState.isPlaceSnippetMode -> {
                            viewModel.setPlaceSnippetMode(false)
                            true
                        }
                        ev.key == Key.Escape && uiState.selectedSnippetId != null -> {
                            viewModel.selectSnippet(null)
                            true
                        }
                        ev.key == Key.Escape && uiState.selectedWaveformId != null -> {
                            viewModel.selectWaveform(null)
                            true
                        }
                        // Delete / Backspace removes selected snippet or selected waveform
                        (ev.key == Key.Delete || ev.key == Key.Backspace) && uiState.selectedSnippetId != null -> {
                            val target = uiState.snippedImages.firstOrNull { it.id == uiState.selectedSnippetId }
                            if (target != null) {
                                viewModel.deleteSnippet(target)
                                true
                            } else {
                                false
                            }
                        }
                        (ev.key == Key.Delete || ev.key == Key.Backspace) && uiState.selectedWaveformId != null -> {
                            val target = uiState.waveforms.firstOrNull { it.id == uiState.selectedWaveformId }
                            if (target != null) {
                                viewModel.deleteWaveform(target)
                                true
                            } else {
                                false
                            }
                        }
                        // Arrow keys (+ Shift for faster movement) precision nudge selected snippet
                        uiState.selectedSnippetId != null && (
                            ev.key == Key.DirectionUp ||
                                ev.key == Key.DirectionDown ||
                                ev.key == Key.DirectionLeft ||
                                ev.key == Key.DirectionRight
                            ) -> {
                            val target = uiState.snippedImages.firstOrNull { it.id == uiState.selectedSnippetId }
                            if (target != null) {
                                val step = if (ev.isShiftPressed) 0.025f else 0.005f
                                when (ev.key) {
                                    Key.DirectionUp -> viewModel.nudgeSnippet(target, 0f, -step)
                                    Key.DirectionDown -> viewModel.nudgeSnippet(target, 0f, step)
                                    Key.DirectionLeft -> viewModel.nudgeSnippet(target, -step, 0f)
                                    Key.DirectionRight -> viewModel.nudgeSnippet(target, step, 0f)
                                }
                                true
                            } else {
                                false
                            }
                        }
                        // Arrow keys (+ Shift for faster movement) precision nudge selected waveform
                        uiState.selectedWaveformId != null && (
                            ev.key == Key.DirectionUp ||
                                ev.key == Key.DirectionDown ||
                                ev.key == Key.DirectionLeft ||
                                ev.key == Key.DirectionRight
                            ) -> {
                            val target = uiState.waveforms.firstOrNull { it.id == uiState.selectedWaveformId }
                            if (target != null) {
                                val step = if (ev.isShiftPressed) 0.025f else 0.005f
                                when (ev.key) {
                                    Key.DirectionUp -> viewModel.nudgeWaveform(target, 0f, -step)
                                    Key.DirectionDown -> viewModel.nudgeWaveform(target, 0f, step)
                                    Key.DirectionLeft -> viewModel.nudgeWaveform(target, -step, 0f)
                                    Key.DirectionRight -> viewModel.nudgeWaveform(target, step, 0f)
                                }
                                true
                            } else {
                                false
                            }
                        }
                        else -> false
                    }
                }
        ) {
        val density = LocalDensity.current
        val constraintsMaxWidth = this@BoxWithConstraints.maxWidth
        val constraintsMaxHeight = this@BoxWithConstraints.maxHeight
        val renderWidthPx = remember(constraintsMaxWidth, constraintsMaxHeight, scrollOrientation.isHorizontal, density) {
            with(density) {
                val basePx = if (scrollOrientation.isHorizontal) {
                    maxOf(constraintsMaxWidth.toPx(), constraintsMaxHeight.toPx() * 1.25f)
                } else {
                    constraintsMaxWidth.toPx()
                }
                basePx.roundToInt().coerceIn(720, 1240)
            }
        }

        LaunchedEffect(
            currentVisiblePageState,
            totalPages,
            renderWidthPx,
            uiState.book?.hasBakedAnnotations,
            uiState.blankPages,
            uiState.rotationDegrees
        ) {
            snapshotFlow { currentVisiblePageState.value }
                .distinctUntilChanged()
                .collect { page ->
                    viewModel.requestVisibleWindow(page, totalPages, renderWidthPx)
                }
        }

        if (uiState.documentMissingError != null) {
            MissingPdfRecoveryView(
                message = uiState.documentMissingError!!,
                onRelocate = { relinkLauncher.launch(arrayOf("application/pdf")) },
                onBackToShelf = onNavigateBack
            )
        } else {
            val onZoomChangedStable = remember<(Boolean) -> Unit> { { zoomed -> isPageZoomed = zoomed } }
            val onSelectHighlightStable = remember<(HighlightEntity) -> Unit>(viewModel) {
                { h -> viewModel.selectHighlight(h.id) }
            }
            val onSelectMaskStable = remember<(MaskEntity?) -> Unit>(viewModel) {
                { m -> viewModel.selectMask(m?.id) }
            }
            val onSelectShapeStable = remember<(ShapeEntity?) -> Unit>(viewModel) {
                { s -> viewModel.selectShape(s?.id) }
            }
            val onSelectSnippetStable = remember<(SnippedImageEntity?) -> Unit>(viewModel) {
                { s -> viewModel.selectSnippet(s?.id) }
            }
            val onSelectWaveformStable = remember<(WaveformEntity?) -> Unit>(viewModel) {
                { w -> viewModel.selectWaveform(w?.id) }
            }
            val onScrollWorkspaceDeltaStable = remember<(Float) -> Unit>(listState) {
                { delta -> listState.dispatchRawDelta(delta) }
            }
            val onPlaceSnippetAtStable = remember<(Int, Float, Float) -> Unit>(viewModel) {
                { pIdx, nx, ny ->
                    viewModel.pasteCapturedSnippet(
                        pageIndex = pIdx,
                        displayCenterX = nx,
                        displayCenterY = ny,
                        fromTapToPlace = true
                    )
                }
            }
            val onAutoScrollWorkspaceStable = remember<(Int, Float) -> Float>(listState, totalPages) {
                { pIdx, delta -> autoScrollWorkspaceForDraggedPage(pIdx, delta) }
            }
            val onSnippetDroppedAtWindowPosStable = remember(
                listState,
                scrollOrientation,
                uiState.rotationDegrees,
                viewModel
            ) {
                { canonicalSnippet: SnippedImageEntity,
                  dispLeft: Float,
                  dispTop: Float,
                  dispRight: Float,
                  dispBottom: Float,
                  dispRotationDegrees: Float,
                  dropWindowX: Float,
                  dropWindowY: Float ->
                    handleSnippetDroppedAtWindowPos(
                        canonicalSnippet = canonicalSnippet,
                        dispLeft = dispLeft,
                        dispTop = dispTop,
                        dispRight = dispRight,
                        dispBottom = dispBottom,
                        dispRotationDegrees = dispRotationDegrees,
                        dropWindowX = dropWindowX,
                        dropWindowY = dropWindowY
                    )
                }
            }
            val zoomController = remember(scrollOrientation.isHorizontal, scrollOrientation.reverseLayout) {
                ZoomableListController()
            }
            val onDoubleTapZoomStable = remember<(Offset?) -> Unit>(zoomController) {
                { windowPos ->
                    val focalInContainer = windowPos?.let { wp ->
                        Offset(
                            x = wp.x - viewportBoundsInWindow.left,
                            y = wp.y - viewportBoundsInWindow.top
                        )
                    }
                    zoomController.toggleDoubleTapZoom(focalInContainer)
                }
            }

            val renderPageItems: LazyListScope.() -> Unit = {
                items(
                    count = totalPages,
                    key = { idx -> idx },
                    contentType = { idx -> if (idx in blankPageIndexSet) "blank" else "pdf" }
                ) { pageIndex ->
                    val pageAnnotations = pageAnnotationsMap[pageIndex] ?: ImmutablePageAnnotations.Empty
                    val scopedHighlightId = uiState.selectedHighlightId?.takeIf { id ->
                        pageAnnotations.highlights.any { it.id == id }
                    }
                    val scopedMaskId = uiState.selectedMaskId?.takeIf { id ->
                        pageAnnotations.masks.any { it.id == id }
                    }
                    val scopedShapeId = uiState.selectedShapeId?.takeIf { id ->
                        pageAnnotations.shapes.any { it.id == id }
                    }
                    val scopedSnippetId = uiState.selectedSnippetId?.takeIf { id ->
                        pageAnnotations.snippedImages.any { it.id == id }
                    }
                    val scopedWaveformId = uiState.selectedWaveformId?.takeIf { id ->
                        pageAnnotations.waveforms.any { it.id == id }
                    }
                    ReaderPageSlot(
                        pageIndex = pageIndex,
                        pageStatesFlow = viewModel.pageStates,
                        pageAspectRatiosFlow = viewModel.pageAspectRatios,
                        pageWordsFlow = viewModel.pageWords,
                        zoomScaleFlow = viewModel.zoomScale,
                        rotationDegrees = uiState.rotationDegrees,
                        themeMode = uiState.themeMode,
                        toolMode = uiState.toolMode,
                        activeHighlightColor = uiState.selectedHighlightColor,
                        activeShapeType = uiState.selectedShapeType,
                        activeShapeColor = uiState.selectedShapeColor,
                        activeWaveformType = uiState.selectedWaveformType,
                        activeWaveformAmplitude = uiState.waveformAmplitude,
                        activeWaveformCycles = uiState.waveformCycles,
                        activeWaveformPhaseDegrees = uiState.waveformPhaseDegrees,
                        activeWaveformColor = uiState.waveformColor,
                        activeWaveformStrokeSize = uiState.waveformStrokeSize,
                        activeWaveformLineStyle = uiState.waveformLineStyle,
                        activeWaveformShowAxes = uiState.waveformShowAxes,
                        activePenColor = uiState.selectedPenColor,
                        activePenSize = uiState.selectedPenSize,
                        isPenEraserActive = uiState.isPenEraserActive,
                        annotations = pageAnnotations,
                        selectedHighlightId = scopedHighlightId,
                        selectedMaskId = scopedMaskId,
                        selectedShapeId = scopedShapeId,
                        selectedSnippetId = scopedSnippetId,
                        selectedWaveformId = scopedWaveformId,
                        isPlaceSnippetMode = uiState.isPlaceSnippetMode,
                        viewportTopInWindow = viewportBoundsInWindow.top,
                        viewportLeftInWindow = viewportBoundsInWindow.left,
                        viewportHeightPx = viewportBoundsInWindow.height,
                        viewportWidthPx = viewportBoundsInWindow.width,
                        getCachedSnippetImage = viewModel::getCachedSnippetImage,
                        loadSnippetImage = viewModel::loadSnippetImage,
                        onZoomChanged = onZoomChangedStable,
                        onZoomScaleChanged = viewModel::setZoomScale,
                        onDoubleTapZoom = onDoubleTapZoomStable,
                        onToggleHud = viewModel::toggleHud,
                        onCreateHighlights = viewModel::createHighlights,
                        onSelectHighlight = onSelectHighlightStable,
                        onCreateMasks = viewModel::createMasks,
                        onToggleMaskOpacity = viewModel::toggleMaskOpacity,
                        onSelectMask = onSelectMaskStable,
                        onCreateShape = viewModel::createShape,
                        onSelectShape = onSelectShapeStable,
                        onUpdateShapeTransform = viewModel::updateShapeTransform,
                        onCreatePenStroke = viewModel::createPenStroke,
                        onErasePenStroke = viewModel::erasePenStroke,
                        onTapTextLocation = viewModel::openNewTextEditor,
                        onTapTextNote = viewModel::openExistingTextEditor,
                        onMoveTextNote = viewModel::moveTextNote,
                        onTapPinLocation = viewModel::openNewPinNoteEditor,
                        onTapNotePin = viewModel::openExistingPinNoteEditor,
                        onCaptureSnippet = viewModel::captureSnippet,
                        onSelectSnippet = onSelectSnippetStable,
                        onUpdateSnippetTransform = viewModel::updateSnippetTransform,
                        onPlaceSnippetAt = onPlaceSnippetAtStable,
                        onAutoScrollWorkspace = onAutoScrollWorkspaceStable,
                        onScrollWorkspaceDelta = onScrollWorkspaceDeltaStable,
                        onSnippetDroppedAtWindowPos = onSnippetDroppedAtWindowPosStable,
                        onCreateWaveform = viewModel::createWaveformInRect,
                        onSelectWaveform = onSelectWaveformStable,
                        onUpdateWaveformTransform = viewModel::updateWaveformTransform
                    )
                }
            }

            // One zoom/pan surface for the whole list: pages never overlap when zoomed,
            // pinch & double-tap stay locked to the exact focal point, and scrolling + fling remain smooth.
            androidx.compose.runtime.key(scrollOrientation.isHorizontal, scrollOrientation.reverseLayout) {
                ZoomableListContainer(
                    listState = listState,
                    isHorizontal = scrollOrientation.isHorizontal,
                    reverseLayout = scrollOrientation.reverseLayout,
                    zoomScaleFlow = viewModel.zoomScale,
                    pinchZoomEnabled = uiState.toolMode == ReaderToolMode.READ && !uiState.isPlaceSnippetMode,
                    singleFingerPanEnabled = (uiState.toolMode == ReaderToolMode.READ || uiState.isPlaceSnippetMode) &&
                        !hasSelectedTransformItem,
                    controller = zoomController,
                    onZoomCommitted = viewModel::setZoomScale,
                    onZoomedChanged = onZoomChangedStable
                ) {
                    if (scrollOrientation.isHorizontal) {
                        LazyRow(
                            state = listState,
                            reverseLayout = scrollOrientation.reverseLayout,
                            userScrollEnabled = readerScrollEnabled,
                            contentPadding = PaddingValues(
                                start = 24.dp,
                                end = 24.dp,
                                top = 56.dp,
                                bottom = 56.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("reader_horizontal_list"),
                            content = renderPageItems
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            reverseLayout = scrollOrientation.reverseLayout,
                            userScrollEnabled = readerScrollEnabled,
                            contentPadding = PaddingValues(
                                start = 6.dp,
                                end = 6.dp,
                                top = 72.dp,
                                bottom = 108.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("reader_vertical_list"),
                            content = renderPageItems
                        )
                    }
                }
            }
        }

        var activeScrubJob by remember { mutableStateOf<Job?>(null) }

        ReaderChromeOverlays(
            uiState = uiState,
            zoomScaleFlow = viewModel.zoomScale,
            totalPages = totalPages,
            currentVisiblePageState = currentVisiblePageState,
            onBack = onNavigateBack,
            onOpenChapters = { viewModel.setChaptersSheetOpen(true) },
            onRotatePdf = viewModel::rotatePdfClockwise,
            onAddBlankPage = viewModel::addBlankPageAfterCurrent,
            onRemoveBlankPage = viewModel::removeCurrentBlankPage,
            onSaveOriginal = viewModel::saveChangesToOriginal,
            onSaveAsCopy = launchSaveAs,
            onToggleTheme = viewModel::toggleThemeMode,
            onOpenAnnotations = { viewModel.setAnnotationsSheetOpen(true) },
            onToggleHud = viewModel::toggleHud,
            onRecolorHighlight = viewModel::recolorHighlight,
            onEditHighlightNote = viewModel::openHighlightNoteEditor,
            onDeleteHighlight = viewModel::deleteHighlight,
            onToggleMaskOpacity = viewModel::toggleMaskOpacity,
            onDeleteMask = viewModel::deleteMask,
            onChangeShapeType = viewModel::changeShapeType,
            onRecolorShape = viewModel::recolorShape,
            onRotateShape = viewModel::rotateShape,
            onResetShapeRotation = viewModel::resetShapeRotation,
            onDeleteShape = viewModel::deleteShape,
            onToggleSnippetAspectLock = viewModel::toggleSnippetAspectLock,
            onRotateSnippet = viewModel::rotateSnippet,
            onResetSnippetRotation = viewModel::resetSnippetRotation,
            onDuplicateSnippet = viewModel::duplicateSnippet,
            onDeleteSnippet = viewModel::deleteSnippet,
            onPasteCapturedSnippet = { pasteAtViewportCenter() },
            onTogglePlaceSnippetMode = viewModel::togglePlaceSnippetMode,
            onCancelPlaceSnippetMode = { viewModel.setPlaceSnippetMode(false) },
            onClearCapturedSnippet = viewModel::clearCapturedSnippet,
            onScrubToPage = { page ->
                val target = page.coerceIn(0, totalPages - 1)
                activeScrubJob?.cancel()
                activeScrubJob = coroutineScope.launch {
                    listState.scrollToItem(target)
                }
            },
            onSelectToolMode = viewModel::setToolMode,
            onSelectHighlightColor = viewModel::selectHighlightColor,
            onSelectShapeType = viewModel::selectShapeType,
            onSelectShapeColor = viewModel::selectShapeColor,
            onSelectPenColor = viewModel::selectPenColor,
            onSelectPenSize = viewModel::selectPenSize,
            onTogglePenEraser = viewModel::togglePenEraser,
            onUndoPen = { viewModel.undoLatestPenStroke(currentVisiblePageState.value) },
            onUndoMask = { viewModel.undoLatestMask(currentVisiblePageState.value) },
            onSelectTextColor = viewModel::selectTextColor,
            onSelectTextSize = viewModel::selectTextSize,
            onSelectWaveformType = viewModel::selectWaveformType,
            onSetWaveformAmplitude = viewModel::setWaveformAmplitude,
            onSetWaveformCycles = viewModel::setWaveformCycles,
            onSetWaveformPhase = viewModel::setWaveformPhaseDegrees,
            onSelectWaveformColor = viewModel::selectWaveformColor,
            onSelectWaveformStrokeSize = viewModel::selectWaveformStrokeSize,
            onToggleWaveformLineStyle = {
                val next = if (uiState.waveformLineStyle == WaveformLineStyle.SOLID) {
                    WaveformLineStyle.DASHED
                } else {
                    WaveformLineStyle.SOLID
                }
                viewModel.selectWaveformLineStyle(next)
            },
            onToggleWaveformShowAxes = viewModel::toggleWaveformShowAxes,
            onPlaceWaveform = { placeWaveformAtViewportCenter() },
            onSelectWaveformSeries = viewModel::selectWaveformSeriesIndex,
            onAddWaveToAxis = viewModel::addWaveToSelectedAxis,
            onToggleWaveformSeriesVisibility = viewModel::toggleWaveformSeriesVisibility,
            onDeleteWaveformSeries = viewModel::deleteWaveformSeries,
            onWaveformInputFocusChanged = { focused -> isWaveformInputFocused = focused },
            onCustomizeWaveform = viewModel::openWaveformCustomizer,
            onBringWaveformToFront = viewModel::bringWaveformToFront,
            onSendWaveformToBack = viewModel::sendWaveformToBack,
            onRotateWaveform = viewModel::rotateWaveform,
            onResetWaveformRotation = viewModel::resetWaveformRotation,
            onDuplicateWaveform = viewModel::duplicateWaveform,
            onDeleteWaveform = viewModel::deleteWaveform,
            onZoomIn = viewModel::zoomIn,
            onZoomOut = viewModel::zoomOut,
            onResetZoom = viewModel::resetZoom
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        )
        }
    }

    uiState.noteEditorTarget?.let { target ->
        NoteEditorSheet(
            target = target,
            onDismiss = viewModel::dismissNoteEditor,
            onSave = viewModel::saveNoteFromEditor,
            onDelete = viewModel::deleteNoteFromEditor
        )
    }

    uiState.textEditorTarget?.let { target ->
        TextEditorSheet(
            target = target,
            defaultColor = uiState.selectedTextColor,
            defaultSize = uiState.selectedTextSize,
            onDismiss = viewModel::dismissTextEditor,
            onSave = viewModel::saveTextFromEditor,
            onDelete = viewModel::deleteTextFromEditor
        )
    }

    if (uiState.isChaptersSheetOpen) {
        ChaptersSheet(
            chapters = uiState.chapters,
            blankPages = uiState.blankPages,
            currentPage = currentVisiblePageState.value,
            isLoading = uiState.isChaptersLoading,
            onSelectChapter = { sourcePage -> viewModel.jumpToChapter(sourcePage) },
            onDismiss = { viewModel.setChaptersSheetOpen(false) }
        )
    }

    if (uiState.isAnnotationsSheetOpen) {
        AnnotationsIndexSheet(
            highlights = uiState.highlights,
            masks = uiState.masks,
            shapes = uiState.shapes,
            penStrokes = uiState.penStrokes,
            textNotes = uiState.textNotes,
            notes = uiState.notes,
            blankPages = uiState.blankPages,
            snippedImages = uiState.snippedImages,
            waveforms = uiState.waveforms,
            onJumpToPage = { page -> viewModel.jumpToPage(page) },
            onDismiss = { viewModel.setAnnotationsSheetOpen(false) }
        )
    }
}

@Composable
private fun FloatingTopHud(
    title: String,
    themeMode: ReaderThemeMode,
    rotationDegrees: Int,
    chaptersCount: Int,
    annotationsCount: Int,
    hasUnsavedChanges: Boolean,
    isSaving: Boolean,
    isCurrentPageUnbakedBlank: Boolean,
    onBack: () -> Unit,
    onOpenChapters: () -> Unit,
    onRotatePdf: () -> Unit,
    onAddBlankPage: () -> Unit,
    onRemoveBlankPage: () -> Unit,
    onSaveOriginal: () -> Unit,
    onSaveAsCopy: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenAnnotations: () -> Unit
) {
    val palette = LocalBookReaderColors.current
    var saveMenuExpanded by remember { mutableStateOf(false) }
    var moreMenuExpanded by remember { mutableStateOf(false) }

    Surface(
        color = palette.hudScrim,
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 4.dp,
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth()
            .border(1.dp, palette.hairline, RoundedCornerShape(18.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("reader_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = palette.inkPrimary
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (hasUnsavedChanges) {
                    val unsavedDesc = stringResource(R.string.unsaved_changes_desc)
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(palette.accent)
                            .semantics { contentDescription = unsavedDesc }
                            .testTag("reader_unsaved_filename_dot")
                    )
                }
            }

            // Dynamic Chapters & Subchapters sheet trigger
            IconButton(
                onClick = onOpenChapters,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("reader_toc_button")
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.FormatListBulleted,
                        contentDescription = stringResource(R.string.action_chapters),
                        tint = if (chaptersCount > 0) palette.inkPrimary else palette.inkMuted
                    )
                    if (chaptersCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(palette.accent)
                        )
                    }
                }
            }

            // Rotate PDF clockwise 90°
            val animatedRotateIcon by animateFloatAsState(
                targetValue = rotationDegrees.toFloat(),
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "rotate_icon_angle"
            )
            IconButton(
                onClick = onRotatePdf,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("reader_rotate_button")
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.RotateRight,
                        contentDescription = stringResource(R.string.action_rotate_pdf),
                        tint = if (rotationDegrees != 0) palette.accent else palette.inkPrimary,
                        modifier = Modifier.graphicsLayer { rotationZ = animatedRotateIcon }
                    )
                    if (rotationDegrees != 0) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(palette.accent)
                        )
                    }
                }
            }

            // Save / Save As menu trigger
            Box {
                IconButton(
                    onClick = { if (!isSaving) saveMenuExpanded = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("reader_save_menu_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            color = palette.accent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = Icons.Outlined.Save,
                                contentDescription = stringResource(R.string.action_save_menu),
                                tint = if (hasUnsavedChanges) palette.accent else palette.inkPrimary
                            )
                            if (hasUnsavedChanges) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(palette.accent)
                                )
                            }
                        }
                    }
                }

                DropdownMenu(
                    expanded = saveMenuExpanded,
                    onDismissRequest = { saveMenuExpanded = false },
                    containerColor = palette.surfaceElevated
                ) {
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Save,
                                contentDescription = null,
                                tint = palette.accent
                            )
                        },
                        text = {
                            Column {
                                Text(
                                    text = stringResource(R.string.save_overwrite_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = stringResource(R.string.save_overwrite_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkMuted
                                )
                            }
                        },
                        trailingIcon = {
                            Text(
                                text = stringResource(R.string.save_shortcut_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkMuted
                            )
                        },
                        onClick = {
                            saveMenuExpanded = false
                            onSaveOriginal()
                        },
                        modifier = Modifier.testTag("menu_save_original")
                    )

                    HorizontalDivider(color = palette.hairline)

                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.FileCopy,
                                contentDescription = null,
                                tint = palette.inkPrimary
                            )
                        },
                        text = {
                            Column {
                                Text(
                                    text = stringResource(R.string.save_as_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = stringResource(R.string.save_as_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkMuted
                                )
                            }
                        },
                        trailingIcon = {
                            Text(
                                text = stringResource(R.string.save_as_shortcut_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkMuted
                            )
                        },
                        onClick = {
                            saveMenuExpanded = false
                            onSaveAsCopy()
                        },
                        modifier = Modifier.testTag("menu_save_as")
                    )
                }
            }

            // Secondary reader options overflow menu
            Box {
                IconButton(
                    onClick = { moreMenuExpanded = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("reader_more_menu_button")
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = stringResource(R.string.action_more_options),
                            tint = palette.inkPrimary
                        )
                        if (annotationsCount > 0) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent)
                            )
                        }
                    }
                }

                DropdownMenu(
                    expanded = moreMenuExpanded,
                    onDismissRequest = { moreMenuExpanded = false },
                    containerColor = palette.surfaceElevated
                ) {
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.NoteAdd,
                                contentDescription = null,
                                tint = palette.inkPrimary
                            )
                        },
                        text = {
                            Text(
                                text = stringResource(R.string.action_add_blank_page),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.inkPrimary
                            )
                        },
                        onClick = {
                            moreMenuExpanded = false
                            onAddBlankPage()
                        },
                        modifier = Modifier.testTag("menu_add_blank_page")
                    )

                    if (isCurrentPageUnbakedBlank) {
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            text = {
                                Text(
                                    text = stringResource(R.string.action_delete_blank_page),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                moreMenuExpanded = false
                                onRemoveBlankPage()
                            },
                            modifier = Modifier.testTag("menu_remove_blank_page")
                        )
                    }

                    HorizontalDivider(color = palette.hairline)

                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Bookmarks,
                                contentDescription = null,
                                tint = if (annotationsCount > 0) palette.accent else palette.inkPrimary
                            )
                        },
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.annotations_title),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.inkPrimary
                                )
                                if (annotationsCount > 0) {
                                    Text(
                                        text = "($annotationsCount)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.accent
                                    )
                                }
                            }
                        },
                        onClick = {
                            moreMenuExpanded = false
                            onOpenAnnotations()
                        },
                        modifier = Modifier.testTag("menu_open_annotations")
                    )

                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                imageVector = if (themeMode == ReaderThemeMode.SEPIA) {
                                    Icons.Outlined.DarkMode
                                } else {
                                    Icons.Outlined.LightMode
                                },
                                contentDescription = null,
                                tint = palette.inkPrimary
                            )
                        },
                        text = {
                            Text(
                                text = stringResource(R.string.action_toggle_theme),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.inkPrimary
                            )
                        },
                        onClick = {
                            moreMenuExpanded = false
                            onToggleTheme()
                        },
                        modifier = Modifier.testTag("menu_toggle_theme")
                    )
                }
            }
        }
    }
}

@Composable
private fun ReaderPageSlot(
    pageIndex: Int,
    pageStatesFlow: StateFlow<Map<Int, PageBitmapState>>,
    pageAspectRatiosFlow: StateFlow<Map<Int, Float>>,
    pageWordsFlow: StateFlow<Map<Int, List<PdfWordBox>>>,
    zoomScaleFlow: StateFlow<Float>,
    rotationDegrees: Int,
    themeMode: ReaderThemeMode,
    toolMode: ReaderToolMode,
    activeHighlightColor: HighlightColor,
    activeShapeType: ShapeType,
    activeShapeColor: PenColor,
    activeWaveformType: WaveformType,
    activeWaveformAmplitude: Float,
    activeWaveformCycles: Float,
    activeWaveformPhaseDegrees: Float,
    activeWaveformColor: PenColor,
    activeWaveformStrokeSize: PenStrokeSize,
    activeWaveformLineStyle: WaveformLineStyle,
    activeWaveformShowAxes: Boolean,
    activePenColor: PenColor,
    activePenSize: PenStrokeSize,
    isPenEraserActive: Boolean,
    annotations: ImmutablePageAnnotations,
    selectedHighlightId: Long?,
    selectedMaskId: Long?,
    selectedShapeId: Long?,
    selectedSnippetId: Long?,
    selectedWaveformId: Long?,
    isPlaceSnippetMode: Boolean,
    viewportTopInWindow: Float,
    viewportLeftInWindow: Float,
    viewportHeightPx: Float,
    viewportWidthPx: Float,
    getCachedSnippetImage: (String) -> ImageBitmap?,
    loadSnippetImage: suspend (String) -> ImageBitmap?,
    onZoomChanged: (Boolean) -> Unit,
    onZoomScaleChanged: (Float) -> Unit,
    onDoubleTapZoom: (Offset?) -> Unit,
    onToggleHud: () -> Unit,
    onCreateHighlights: (Int, List<SnappedTextRect>, Long?) -> Unit,
    onSelectHighlight: (HighlightEntity) -> Unit,
    onCreateMasks: (Int, List<SnappedTextRect>) -> Unit,
    onToggleMaskOpacity: (MaskEntity) -> Unit,
    onSelectMask: (MaskEntity?) -> Unit,
    onCreateShape: (Int, Float, Float, Float, Float) -> Unit,
    onSelectShape: (ShapeEntity?) -> Unit,
    onUpdateShapeTransform: (ShapeEntity, Float, Float, Float, Float, Float) -> Unit,
    onCreatePenStroke: (Int, List<Pair<Float, Float>>, Long?) -> Unit,
    onErasePenStroke: (PenStrokeEntity) -> Unit,
    onTapTextLocation: (Int, Float, Float, Long?) -> Unit,
    onTapTextNote: (TextNoteEntity) -> Unit,
    onMoveTextNote: (TextNoteEntity, Float, Float) -> Unit,
    onTapPinLocation: (Int, Float, Float) -> Unit,
    onTapNotePin: (PageNoteEntity) -> Unit,
    onCaptureSnippet: (Int, Float, Float, Float, Float) -> Unit,
    onSelectSnippet: (SnippedImageEntity?) -> Unit,
    onUpdateSnippetTransform: (SnippedImageEntity, Float, Float, Float, Float, Float) -> Unit,
    onPlaceSnippetAt: (Int, Float, Float) -> Unit,
    onAutoScrollWorkspace: (Int, Float) -> Float,
    onScrollWorkspaceDelta: (Float) -> Unit,
    onSnippetDroppedAtWindowPos: (SnippedImageEntity, Float, Float, Float, Float, Float, Float, Float) -> Boolean,
    onCreateWaveform: (Int, Float, Float, Float, Float) -> Unit,
    onSelectWaveform: (WaveformEntity?) -> Unit,
    onUpdateWaveformTransform: (WaveformEntity, Float, Float, Float, Float, Float) -> Unit
) {
    val pageStateFlow = remember(pageIndex, pageStatesFlow) {
        pageStatesFlow
            .map { it[pageIndex] ?: PageBitmapState.Loading }
            .distinctUntilChanged()
    }
    val bitmapState by pageStateFlow.collectAsStateWithLifecycle(initialValue = PageBitmapState.Loading)

    val aspectFlow = remember(pageIndex, pageAspectRatiosFlow) {
        pageAspectRatiosFlow
            .map { it[pageIndex] ?: it[0] }
            .distinctUntilChanged()
    }
    val knownAspectRatio by aspectFlow.collectAsStateWithLifecycle(initialValue = null)

    val pageWordListFlow = remember(pageIndex, pageWordsFlow) {
        pageWordsFlow
            .map { it[pageIndex].orEmpty() }
            .distinctUntilChanged()
    }
    val wordBoxes by pageWordListFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    PdfPageCanvas(
        pageIndex = pageIndex,
        bitmapState = bitmapState,
        wordBoxes = wordBoxes,
        rotationDegrees = rotationDegrees,
        zoomScaleFlow = zoomScaleFlow,
        knownDisplayAspectRatio = knownAspectRatio,
        themeMode = themeMode,
        toolMode = toolMode,
        activeHighlightColor = activeHighlightColor,
        activeShapeType = activeShapeType,
        activeShapeColor = activeShapeColor,
        activeWaveformType = activeWaveformType,
        activeWaveformAmplitude = activeWaveformAmplitude,
        activeWaveformCycles = activeWaveformCycles,
        activeWaveformPhaseDegrees = activeWaveformPhaseDegrees,
        activeWaveformColor = activeWaveformColor,
        activeWaveformStrokeSize = activeWaveformStrokeSize,
        activeWaveformLineStyle = activeWaveformLineStyle,
        activeWaveformShowAxes = activeWaveformShowAxes,
        activePenColor = activePenColor,
        activePenSize = activePenSize,
        isPenEraserActive = isPenEraserActive,
        annotations = annotations,
        selectedHighlightId = selectedHighlightId,
        selectedMaskId = selectedMaskId,
        selectedShapeId = selectedShapeId,
        selectedSnippetId = selectedSnippetId,
        selectedWaveformId = selectedWaveformId,
        isPlaceSnippetMode = isPlaceSnippetMode,
        viewportTopInWindow = viewportTopInWindow,
        viewportLeftInWindow = viewportLeftInWindow,
        viewportHeightPx = viewportHeightPx,
        viewportWidthPx = viewportWidthPx,
        getCachedSnippetImage = getCachedSnippetImage,
        loadSnippetImage = loadSnippetImage,
        onZoomChanged = onZoomChanged,
        onZoomScaleChanged = onZoomScaleChanged,
        onDoubleTapZoom = onDoubleTapZoom,
        onToggleHud = onToggleHud,
        onCreateHighlights = remember(pageIndex, onCreateHighlights) {
            { rects, snippetId -> onCreateHighlights(pageIndex, rects, snippetId) }
        },
        onSelectHighlight = onSelectHighlight,
        onCreateMasks = remember(pageIndex, onCreateMasks) {
            { rects -> onCreateMasks(pageIndex, rects) }
        },
        onToggleMaskOpacity = onToggleMaskOpacity,
        onSelectMask = onSelectMask,
        onCreateShape = remember(pageIndex, onCreateShape) {
            { sx, sy, ex, ey -> onCreateShape(pageIndex, sx, sy, ex, ey) }
        },
        onSelectShape = onSelectShape,
        onUpdateShapeTransform = onUpdateShapeTransform,
        onCreatePenStroke = remember(pageIndex, onCreatePenStroke) {
            { pts, snippetId -> onCreatePenStroke(pageIndex, pts, snippetId) }
        },
        onErasePenStroke = onErasePenStroke,
        onTapTextLocation = remember(pageIndex, onTapTextLocation) {
            { x, y, snippetId -> onTapTextLocation(pageIndex, x, y, snippetId) }
        },
        onTapTextNote = onTapTextNote,
        onMoveTextNote = onMoveTextNote,
        onTapPinLocation = remember(pageIndex, onTapPinLocation) {
            { x, y -> onTapPinLocation(pageIndex, x, y) }
        },
        onTapNotePin = onTapNotePin,
        onCaptureSnippet = remember(pageIndex, onCaptureSnippet) {
            { l, t, r, b -> onCaptureSnippet(pageIndex, l, t, r, b) }
        },
        onSelectSnippet = onSelectSnippet,
        onUpdateSnippetTransform = onUpdateSnippetTransform,
        onPlaceSnippetAt = remember(pageIndex, onPlaceSnippetAt) {
            { nx, ny -> onPlaceSnippetAt(pageIndex, nx, ny) }
        },
        onAutoScrollWorkspace = remember(pageIndex, onAutoScrollWorkspace) {
            { delta -> onAutoScrollWorkspace(pageIndex, delta) }
        },
        onScrollWorkspaceDelta = onScrollWorkspaceDelta,
        onSnippetDroppedAtWindowPos = onSnippetDroppedAtWindowPos,
        onCreateWaveform = remember(pageIndex, onCreateWaveform) {
            { l, t, r, b -> onCreateWaveform(pageIndex, l, t, r, b) }
        },
        onSelectWaveform = onSelectWaveform,
        onUpdateWaveformTransform = onUpdateWaveformTransform
    )
}

@Composable
private fun ReaderChromeOverlays(
    uiState: ReaderUiState,
    zoomScaleFlow: StateFlow<Float>,
    totalPages: Int,
    currentVisiblePageState: State<Int>,
    onBack: () -> Unit,
    onOpenChapters: () -> Unit,
    onRotatePdf: () -> Unit,
    onAddBlankPage: () -> Unit,
    onRemoveBlankPage: () -> Unit,
    onSaveOriginal: () -> Unit,
    onSaveAsCopy: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenAnnotations: () -> Unit,
    onToggleHud: () -> Unit,
    onRecolorHighlight: (HighlightEntity, HighlightColor) -> Unit,
    onEditHighlightNote: (HighlightEntity) -> Unit,
    onDeleteHighlight: (HighlightEntity) -> Unit,
    onToggleMaskOpacity: (MaskEntity) -> Unit,
    onDeleteMask: (MaskEntity) -> Unit,
    onChangeShapeType: (ShapeEntity, ShapeType) -> Unit,
    onRecolorShape: (ShapeEntity, PenColor) -> Unit,
    onRotateShape: (ShapeEntity, Float) -> Unit,
    onResetShapeRotation: (ShapeEntity) -> Unit,
    onDeleteShape: (ShapeEntity) -> Unit,
    onToggleSnippetAspectLock: (SnippedImageEntity) -> Unit,
    onRotateSnippet: (SnippedImageEntity, Float) -> Unit,
    onResetSnippetRotation: (SnippedImageEntity) -> Unit,
    onDuplicateSnippet: (SnippedImageEntity) -> Unit,
    onDeleteSnippet: (SnippedImageEntity) -> Unit,
    onPasteCapturedSnippet: () -> Unit,
    onTogglePlaceSnippetMode: () -> Unit,
    onCancelPlaceSnippetMode: () -> Unit,
    onClearCapturedSnippet: () -> Unit,
    onScrubToPage: (Int) -> Unit,
    onSelectToolMode: (ReaderToolMode) -> Unit,
    onSelectHighlightColor: (HighlightColor) -> Unit,
    onSelectShapeType: (ShapeType) -> Unit,
    onSelectShapeColor: (PenColor) -> Unit,
    onSelectPenColor: (PenColor) -> Unit,
    onSelectPenSize: (PenStrokeSize) -> Unit,
    onTogglePenEraser: () -> Unit,
    onUndoPen: () -> Unit,
    onUndoMask: () -> Unit,
    onSelectTextColor: (PenColor) -> Unit,
    onSelectTextSize: (TextSizePreset) -> Unit,
    onSelectWaveformType: (WaveformType) -> Unit,
    onSetWaveformAmplitude: (Float) -> Unit,
    onSetWaveformCycles: (Float) -> Unit,
    onSetWaveformPhase: (Float) -> Unit,
    onSelectWaveformColor: (PenColor) -> Unit,
    onSelectWaveformStrokeSize: (PenStrokeSize) -> Unit,
    onToggleWaveformLineStyle: () -> Unit,
    onToggleWaveformShowAxes: () -> Unit,
    onPlaceWaveform: () -> Unit,
    onSelectWaveformSeries: (Int) -> Unit,
    onAddWaveToAxis: () -> Unit,
    onToggleWaveformSeriesVisibility: (Int) -> Unit,
    onDeleteWaveformSeries: (Int) -> Unit,
    onWaveformInputFocusChanged: (Boolean) -> Unit,
    onCustomizeWaveform: (WaveformEntity) -> Unit,
    onBringWaveformToFront: (WaveformEntity) -> Unit,
    onSendWaveformToBack: (WaveformEntity) -> Unit,
    onRotateWaveform: (WaveformEntity, Float) -> Unit,
    onResetWaveformRotation: (WaveformEntity) -> Unit,
    onDuplicateWaveform: (WaveformEntity) -> Unit,
    onDeleteWaveform: (WaveformEntity) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onResetZoom: () -> Unit
) {
    val palette = LocalBookReaderColors.current
    val hudSlideSpring = remember {
        spring<androidx.compose.ui.unit.IntOffset>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Active Tap-to-Place banner (visible whether HUD is open or hidden so user can scroll freely and drop anywhere)
        val placeBannerTopPadding by animateDpAsState(
            targetValue = if (uiState.isHudVisible) 74.dp else 12.dp,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "place_banner_top"
        )
        AnimatedVisibility(
            visible = uiState.isPlaceSnippetMode && uiState.capturedSnippet != null,
            enter = fadeIn(tween(160)) + slideInVertically(hudSlideSpring) { -it / 2 },
            exit = fadeOut(tween(130)) + slideOutVertically(hudSlideSpring) { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = placeBannerTopPadding, start = 16.dp, end = 68.dp)
        ) {
            Surface(
                color = palette.accent,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                shadowElevation = 5.dp,
                modifier = Modifier.testTag("place_snippet_banner")
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TouchApp,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.snip_place_mode_hint),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f),
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = CircleShape,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onCancelPlaceSnippetMode)
                            .testTag("place_snippet_cancel_button")
                    ) {
                        Text(
                            text = stringResource(R.string.snip_place_cancel),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Active mode hint pill when HUD is hidden
        val modeHintText = when {
            uiState.isPlaceSnippetMode -> null
            uiState.toolMode == ReaderToolMode.HIGHLIGHT -> stringResource(R.string.reader_hint_highlight)
            uiState.toolMode == ReaderToolMode.MASK -> stringResource(R.string.reader_hint_mask)
            uiState.toolMode == ReaderToolMode.SHAPE -> stringResource(R.string.reader_hint_shape)
            uiState.toolMode == ReaderToolMode.ERASER -> stringResource(R.string.reader_hint_eraser)
            uiState.toolMode == ReaderToolMode.PEN -> stringResource(R.string.reader_hint_pen)
            uiState.toolMode == ReaderToolMode.TEXT -> stringResource(R.string.reader_hint_text)
            uiState.toolMode == ReaderToolMode.PIN_NOTE -> stringResource(R.string.reader_hint_pin)
            uiState.toolMode == ReaderToolMode.SNIP -> stringResource(R.string.reader_hint_snip)
            uiState.toolMode == ReaderToolMode.WAVEFORM -> stringResource(R.string.reader_hint_waveform)
            else -> null
        }

        AnimatedVisibility(
            visible = modeHintText != null && !uiState.isHudVisible,
            enter = fadeIn(tween(180)) + slideInVertically(hudSlideSpring) { -it / 2 },
            exit = fadeOut(tween(140)) + slideOutVertically(hudSlideSpring) { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp, start = 16.dp, end = 16.dp)
        ) {
            Surface(
                color = palette.hudScrim,
                shape = CircleShape,
                modifier = Modifier
                    .border(1.dp, palette.hairline, CircleShape)
                    .clickable(onClick = onToggleHud)
            ) {
                Text(
                    text = modeHintText.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        // Quick Reset Zoom pill when zoomed != 100% and HUD is hidden (positioned left of circular Read button)
        FloatingZoomResetPill(
            zoomScaleFlow = zoomScaleFlow,
            isHudVisible = uiState.isHudVisible,
            onResetZoom = onResetZoom,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 12.dp, end = 68.dp)
        )

        // Minimalist Floating Top HUD
        AnimatedVisibility(
            visible = uiState.isHudVisible,
            enter = fadeIn(tween(180)) + slideInVertically(hudSlideSpring) { -it - 32 },
            exit = fadeOut(tween(150)) + slideOutVertically(hudSlideSpring) { -it - 32 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            val currentVisiblePage = currentVisiblePageState.value
            val isCurrentPageUnbakedBlank = remember(uiState.blankPages, currentVisiblePage) {
                uiState.blankPages.any { it.pageIndex == currentVisiblePage }
            }
            FloatingTopHud(
                title = uiState.book?.title ?: "",
                themeMode = uiState.themeMode,
                rotationDegrees = uiState.rotationDegrees,
                chaptersCount = uiState.chapters.size,
                annotationsCount = uiState.highlights.size + uiState.masks.size +
                    uiState.shapes.size + uiState.penStrokes.size + uiState.textNotes.size +
                    uiState.notes.size + uiState.blankPages.size + uiState.snippedImages.size +
                    uiState.waveforms.size,
                hasUnsavedChanges = uiState.book?.hasUnsavedChanges ?: false,
                isSaving = uiState.isSavingPdf,
                isCurrentPageUnbakedBlank = isCurrentPageUnbakedBlank,
                onBack = onBack,
                onOpenChapters = onOpenChapters,
                onRotatePdf = onRotatePdf,
                onAddBlankPage = onAddBlankPage,
                onRemoveBlankPage = onRemoveBlankPage,
                onSaveOriginal = onSaveOriginal,
                onSaveAsCopy = onSaveAsCopy,
                onToggleTheme = onToggleTheme,
                onOpenAnnotations = onOpenAnnotations
            )
        }

        // Brief loading pill while generating & saving the modified PDF (visible even if HUD is hidden)
        val savingBannerTopPadding by animateDpAsState(
            targetValue = if (uiState.isHudVisible) 74.dp else 14.dp,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "saving_banner_offset"
        )
        AnimatedVisibility(
            visible = uiState.isSavingPdf,
            enter = fadeIn(tween(150)) + slideInVertically(hudSlideSpring) { -it / 2 },
            exit = fadeOut(tween(140)) + slideOutVertically(hudSlideSpring) { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = savingBannerTopPadding, start = 16.dp, end = 16.dp)
        ) {
            Surface(
                color = palette.surfaceElevated,
                shape = CircleShape,
                tonalElevation = 4.dp,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .border(1.dp, palette.accent.copy(alpha = 0.4f), CircleShape)
                    .testTag("reader_saving_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    CircularProgressIndicator(
                        color = palette.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.save_in_progress),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkPrimary,
                        maxLines = 1
                    )
                }
            }
        }

        // Circular Top-Right Quick "Read" Button (exact working copy of Read mode button with Read logo)
        val topRightReadTopPadding by animateDpAsState(
            targetValue = if (uiState.isHudVisible) 74.dp else 12.dp,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "top_right_read_offset"
        )
        FloatingTopRightReadButton(
            isReadMode = uiState.toolMode == ReaderToolMode.READ,
            onClick = { onSelectToolMode(ReaderToolMode.READ) },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = topRightReadTopPadding, end = 14.dp)
        )

        // Selected Highlight, Mask, Shape, or Snipped Image floating quick action bar
        val selectedHighlight = remember(uiState.selectedHighlightId, uiState.highlights) {
            uiState.highlights.firstOrNull { it.id == uiState.selectedHighlightId }
        }
        val selectedMask = remember(uiState.selectedMaskId, uiState.masks) {
            uiState.masks.firstOrNull { it.id == uiState.selectedMaskId }
        }
        val selectedShape = remember(uiState.selectedShapeId, uiState.shapes) {
            uiState.shapes.firstOrNull { it.id == uiState.selectedShapeId }
        }
        val selectedSnippet = remember(uiState.selectedSnippetId, uiState.snippedImages) {
            uiState.snippedImages.firstOrNull { it.id == uiState.selectedSnippetId }
        }
        val selectedWaveform = remember(uiState.selectedWaveformId, uiState.waveforms) {
            uiState.waveforms.firstOrNull { it.id == uiState.selectedWaveformId }
        }

        val hasClipboardBar = uiState.capturedSnippet != null && uiState.toolMode != ReaderToolMode.SNIP
        val targetBottomBarClearance = when {
            !uiState.isHudVisible -> 18.dp
            uiState.toolMode == ReaderToolMode.WAVEFORM -> when {
                selectedWaveform != null && hasClipboardBar -> 372.dp
                selectedWaveform != null -> 334.dp
                hasClipboardBar -> 328.dp
                else -> 290.dp
            }
            uiState.toolMode == ReaderToolMode.SHAPE ||
                uiState.toolMode == ReaderToolMode.PEN ||
                uiState.toolMode == ReaderToolMode.ERASER ||
                uiState.toolMode == ReaderToolMode.TEXT -> if (hasClipboardBar) 210.dp else 174.dp
            uiState.toolMode == ReaderToolMode.HIGHLIGHT ||
                uiState.toolMode == ReaderToolMode.MASK ||
                uiState.toolMode == ReaderToolMode.SNIP -> if (hasClipboardBar) 180.dp else 142.dp
            else -> if (hasClipboardBar) 144.dp else 102.dp
        }
        val animatedBottomClearance by animateDpAsState(
            targetValue = targetBottomBarClearance,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "action_bar_clearance"
        )

        AnimatedVisibility(
            visible = selectedHighlight != null,
            enter = fadeIn(tween(160)) + slideInVertically(hudSlideSpring) { it / 2 },
            exit = fadeOut(tween(130)) + slideOutVertically(hudSlideSpring) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp)
                .padding(bottom = animatedBottomClearance)
        ) {
            selectedHighlight?.let { h ->
                HighlightActionBar(
                    highlight = h,
                    onRecolor = { color -> onRecolorHighlight(h, color) },
                    onEditNote = { onEditHighlightNote(h) },
                    onDelete = { onDeleteHighlight(h) }
                )
            }
        }

        AnimatedVisibility(
            visible = selectedMask != null,
            enter = fadeIn(tween(160)) + slideInVertically(hudSlideSpring) { it / 2 },
            exit = fadeOut(tween(130)) + slideOutVertically(hudSlideSpring) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp)
                .padding(bottom = animatedBottomClearance)
        ) {
            selectedMask?.let { m ->
                MaskActionBar(
                    mask = m,
                    onToggleOpacity = { onToggleMaskOpacity(m) },
                    onDelete = { onDeleteMask(m) }
                )
            }
        }

        AnimatedVisibility(
            visible = selectedShape != null,
            enter = fadeIn(tween(160)) + slideInVertically(hudSlideSpring) { it / 2 },
            exit = fadeOut(tween(130)) + slideOutVertically(hudSlideSpring) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp)
                .padding(bottom = animatedBottomClearance)
        ) {
            selectedShape?.let { s ->
                ShapeActionBar(
                    shape = s,
                    onChangeType = { type -> onChangeShapeType(s, type) },
                    onRecolor = { color -> onRecolorShape(s, color) },
                    onRotateLeft = { onRotateShape(s, -15f) },
                    onRotateRight = { onRotateShape(s, 15f) },
                    onResetRotation = { onResetShapeRotation(s) },
                    onDelete = { onDeleteShape(s) }
                )
            }
        }

        AnimatedVisibility(
            visible = selectedSnippet != null,
            enter = fadeIn(tween(160)) + slideInVertically(hudSlideSpring) { it / 2 },
            exit = fadeOut(tween(130)) + slideOutVertically(hudSlideSpring) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp)
                .padding(bottom = animatedBottomClearance)
        ) {
            selectedSnippet?.let { sn ->
                SnippetActionBar(
                    snippet = sn,
                    onToggleAspectLock = { onToggleSnippetAspectLock(sn) },
                    onRotateLeft = { onRotateSnippet(sn, -15f) },
                    onRotateRight = { onRotateSnippet(sn, 15f) },
                    onResetRotation = { onResetSnippetRotation(sn) },
                    onDuplicate = { onDuplicateSnippet(sn) },
                    onDelete = { onDeleteSnippet(sn) }
                )
            }
        }

        AnimatedVisibility(
            visible = selectedWaveform != null,
            enter = fadeIn(tween(160)) + slideInVertically(hudSlideSpring) { it / 2 },
            exit = fadeOut(tween(130)) + slideOutVertically(hudSlideSpring) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp)
                .padding(bottom = animatedBottomClearance)
        ) {
            selectedWaveform?.let { wf ->
                WaveformActionBar(
                    waveform = wf,
                    onCustomize = { onCustomizeWaveform(wf) },
                    onBringToFront = { onBringWaveformToFront(wf) },
                    onSendToBack = { onSendWaveformToBack(wf) },
                    onRotateLeft = { onRotateWaveform(wf, -15f) },
                    onRotateRight = { onRotateWaveform(wf, 15f) },
                    onResetRotation = { onResetWaveformRotation(wf) },
                    onDuplicate = { onDuplicateWaveform(wf) },
                    onDelete = { onDeleteWaveform(wf) }
                )
            }
        }

        // Compact Bottom Pill with Expandable Contextual Sub-Tray
        AnimatedVisibility(
            visible = uiState.isHudVisible,
            enter = fadeIn(tween(180)) + slideInVertically(hudSlideSpring) { it + 32 },
            exit = fadeOut(tween(150)) + slideOutVertically(hudSlideSpring) { it + 32 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            val currentVisiblePage = currentVisiblePageState.value
            val currentPageStrokeCount = remember(uiState.penStrokes, currentVisiblePage) {
                uiState.penStrokes.count { it.pageIndex == currentVisiblePage }
            }
            val currentPageMaskCount = remember(uiState.masks, currentVisiblePage) {
                uiState.masks.count { it.pageIndex == currentVisiblePage }
            }
            FloatingBottomHud(
                currentPage = currentVisiblePage,
                totalPages = totalPages,
                zoomScaleFlow = zoomScaleFlow,
                toolMode = uiState.toolMode,
                selectedHighlightColor = uiState.selectedHighlightColor,
                selectedShapeType = uiState.selectedShapeType,
                selectedShapeColor = uiState.selectedShapeColor,
                selectedWaveformType = uiState.selectedWaveformType,
                waveformAmplitude = uiState.waveformAmplitude,
                waveformCycles = uiState.waveformCycles,
                waveformPhaseDegrees = uiState.waveformPhaseDegrees,
                waveformColor = uiState.waveformColor,
                waveformStrokeSize = uiState.waveformStrokeSize,
                waveformLineStyle = uiState.waveformLineStyle,
                waveformShowAxes = uiState.waveformShowAxes,
                selectedWaveform = selectedWaveform,
                activeWaveformSeriesIndex = uiState.activeWaveformSeriesIndex,
                selectedPenColor = uiState.selectedPenColor,
                selectedPenSize = uiState.selectedPenSize,
                isPenEraserActive = uiState.isPenEraserActive,
                canUndoPen = currentPageStrokeCount > 0,
                canUndoMask = currentPageMaskCount > 0,
                hasSelectedMask = selectedMask != null,
                selectedTextColor = uiState.selectedTextColor,
                selectedTextSize = uiState.selectedTextSize,
                capturedSnippet = uiState.capturedSnippet,
                isPlaceSnippetMode = uiState.isPlaceSnippetMode,
                onScrubToPage = onScrubToPage,
                onZoomIn = onZoomIn,
                onZoomOut = onZoomOut,
                onResetZoom = onResetZoom,
                onSelectToolMode = onSelectToolMode,
                onSelectHighlightColor = onSelectHighlightColor,
                onSelectShapeType = onSelectShapeType,
                onSelectShapeColor = onSelectShapeColor,
                onSelectWaveformType = onSelectWaveformType,
                onSetWaveformAmplitude = onSetWaveformAmplitude,
                onSetWaveformCycles = onSetWaveformCycles,
                onSetWaveformPhase = onSetWaveformPhase,
                onSelectWaveformColor = onSelectWaveformColor,
                onSelectWaveformStrokeSize = onSelectWaveformStrokeSize,
                onToggleWaveformLineStyle = onToggleWaveformLineStyle,
                onToggleWaveformShowAxes = onToggleWaveformShowAxes,
                onPlaceWaveform = onPlaceWaveform,
                onSelectWaveformSeries = onSelectWaveformSeries,
                onAddWaveToAxis = onAddWaveToAxis,
                onToggleWaveformSeriesVisibility = onToggleWaveformSeriesVisibility,
                onDeleteWaveformSeries = onDeleteWaveformSeries,
                onWaveformInputFocusChanged = onWaveformInputFocusChanged,
                onSelectPenColor = onSelectPenColor,
                onSelectPenSize = onSelectPenSize,
                onTogglePenEraser = onTogglePenEraser,
                onUndoPen = onUndoPen,
                onUndoMask = onUndoMask,
                onDeleteSelectedMask = { selectedMask?.let { onDeleteMask(it) } },
                onSelectTextColor = onSelectTextColor,
                onSelectTextSize = onSelectTextSize,
                onPasteCapturedSnippet = onPasteCapturedSnippet,
                onTogglePlaceSnippetMode = onTogglePlaceSnippetMode,
                onClearCapturedSnippet = onClearCapturedSnippet
            )
        }
    }
}

@Composable
private fun FloatingTopRightReadButton(
    isReadMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalBookReaderColors.current
    val containerColor by animateColorAsState(
        targetValue = if (isReadMode) palette.accent else palette.hudScrim,
        animationSpec = tween(durationMillis = 160),
        label = "top_right_read_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isReadMode) MaterialTheme.colorScheme.onPrimary else palette.inkPrimary,
        animationSpec = tween(durationMillis = 160),
        label = "top_right_read_fg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isReadMode) palette.accent else palette.hairline,
        animationSpec = tween(durationMillis = 160),
        label = "top_right_read_border"
    )
    val scale by animateFloatAsState(
        targetValue = if (isReadMode) 1.04f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "top_right_read_scale"
    )

    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = CircleShape,
        shadowElevation = if (isReadMode) 6.dp else 4.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .border(1.dp, borderColor, CircleShape)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("top_right_read_button")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Outlined.ChromeReaderMode,
                contentDescription = stringResource(R.string.tool_read),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun FloatingZoomResetPill(
    zoomScaleFlow: StateFlow<Float>,
    isHudVisible: Boolean,
    onResetZoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalBookReaderColors.current
    val zoomScale by zoomScaleFlow.collectAsStateWithLifecycle()
    AnimatedVisibility(
        visible = !isHudVisible && abs(zoomScale - 1f) > 0.03f,
        enter = fadeIn(tween(160)),
        exit = fadeOut(tween(130)),
        modifier = modifier
    ) {
        val pct = (zoomScale * 100f).roundToInt()
        Surface(
            color = palette.hudScrim,
            shape = CircleShape,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .border(1.dp, palette.hairline, CircleShape)
                .clip(CircleShape)
                .clickable(onClick = onResetZoom)
                .testTag("reader_floating_zoom_reset")
        ) {
            Text(
                text = "$pct% • 100%",
                style = MaterialTheme.typography.labelMedium,
                color = palette.accent,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            )
        }
    }
}

@Composable
private fun FloatingBottomHud(
    currentPage: Int,
    totalPages: Int,
    zoomScaleFlow: StateFlow<Float>,
    toolMode: ReaderToolMode,
    selectedHighlightColor: HighlightColor,
    selectedShapeType: ShapeType,
    selectedShapeColor: PenColor,
    selectedWaveformType: WaveformType,
    waveformAmplitude: Float,
    waveformCycles: Float,
    waveformPhaseDegrees: Float,
    waveformColor: PenColor,
    waveformStrokeSize: PenStrokeSize,
    waveformLineStyle: WaveformLineStyle,
    waveformShowAxes: Boolean,
    selectedWaveform: WaveformEntity?,
    activeWaveformSeriesIndex: Int,
    selectedPenColor: PenColor,
    selectedPenSize: PenStrokeSize,
    isPenEraserActive: Boolean,
    canUndoPen: Boolean,
    canUndoMask: Boolean,
    hasSelectedMask: Boolean,
    selectedTextColor: PenColor,
    selectedTextSize: TextSizePreset,
    capturedSnippet: CapturedSnippet?,
    isPlaceSnippetMode: Boolean,
    onScrubToPage: (Int) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onResetZoom: () -> Unit,
    onSelectToolMode: (ReaderToolMode) -> Unit,
    onSelectHighlightColor: (HighlightColor) -> Unit,
    onSelectShapeType: (ShapeType) -> Unit,
    onSelectShapeColor: (PenColor) -> Unit,
    onSelectWaveformType: (WaveformType) -> Unit,
    onSetWaveformAmplitude: (Float) -> Unit,
    onSetWaveformCycles: (Float) -> Unit,
    onSetWaveformPhase: (Float) -> Unit,
    onSelectWaveformColor: (PenColor) -> Unit,
    onSelectWaveformStrokeSize: (PenStrokeSize) -> Unit,
    onToggleWaveformLineStyle: () -> Unit,
    onToggleWaveformShowAxes: () -> Unit,
    onPlaceWaveform: () -> Unit,
    onSelectWaveformSeries: (Int) -> Unit,
    onAddWaveToAxis: () -> Unit,
    onToggleWaveformSeriesVisibility: (Int) -> Unit,
    onDeleteWaveformSeries: (Int) -> Unit,
    onWaveformInputFocusChanged: (Boolean) -> Unit,
    onSelectPenColor: (PenColor) -> Unit,
    onSelectPenSize: (PenStrokeSize) -> Unit,
    onTogglePenEraser: () -> Unit,
    onUndoPen: () -> Unit,
    onUndoMask: () -> Unit,
    onDeleteSelectedMask: () -> Unit,
    onSelectTextColor: (PenColor) -> Unit,
    onSelectTextSize: (TextSizePreset) -> Unit,
    onPasteCapturedSnippet: () -> Unit,
    onTogglePlaceSnippetMode: () -> Unit,
    onClearCapturedSnippet: () -> Unit
) {
    val palette = LocalBookReaderColors.current
    val zoomScale by zoomScaleFlow.collectAsStateWithLifecycle()
    var dragSliderPage by remember { mutableStateOf<Float?>(null) }
    var lastScrubbedPage by remember { mutableIntStateOf(-1) }
    val displayPageIndex = dragSliderPage?.roundToInt()?.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
        ?: currentPage

    Surface(
        color = palette.hudScrim,
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 5.dp,
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .border(1.dp, palette.hairline, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            // Single compact row combining Page Scrubber + Page Counter + Inline Zoom Pill
            val zoomPercent = (zoomScale * 100f).roundToInt()
            val isDefaultZoom = abs(zoomScale - 1f) <= 0.02f
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (totalPages > 1) {
                    Slider(
                        value = dragSliderPage ?: currentPage.toFloat(),
                        onValueChange = { value ->
                            dragSliderPage = value
                            val target = value.roundToInt().coerceIn(0, totalPages - 1)
                            if (target != lastScrubbedPage) {
                                lastScrubbedPage = target
                                onScrubToPage(target)
                            }
                        },
                        onValueChangeFinished = {
                            dragSliderPage = null
                            lastScrubbedPage = -1
                        },
                        valueRange = 0f..(totalPages - 1).toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accent,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.hairline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp)
                            .testTag("reader_page_slider")
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                Text(
                    text = "${displayPageIndex + 1}/$totalPages",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.inkPrimary,
                    modifier = Modifier.testTag("reader_page_counter")
                )

                Surface(
                    color = palette.card,
                    shape = CircleShape,
                    modifier = Modifier.border(1.dp, palette.hairline, CircleShape)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .clickable(enabled = zoomScale > 0.52f, onClick = onZoomOut)
                                .testTag("reader_zoom_out_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ZoomOut,
                                contentDescription = stringResource(R.string.zoom_out),
                                tint = if (zoomScale > 0.52f) palette.inkPrimary else palette.inkMuted.copy(alpha = 0.4f),
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(enabled = !isDefaultZoom, onClick = onResetZoom)
                                .padding(horizontal = 5.dp, vertical = 3.dp)
                                .testTag("reader_zoom_reset_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.zoom_percent_format, zoomPercent),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isDefaultZoom) palette.inkPrimary else palette.accent
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .clickable(enabled = zoomScale < 2.98f, onClick = onZoomIn)
                                .testTag("reader_zoom_in_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ZoomIn,
                                contentDescription = stringResource(R.string.zoom_in),
                                tint = if (zoomScale < 2.98f) palette.inkPrimary else palette.inkMuted.copy(alpha = 0.4f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            // Compact Captured Snippet Paste strip (stays visible after snapping so user can scroll smoothly and click Paste anywhere)
            AnimatedVisibility(
                visible = capturedSnippet != null && toolMode != ReaderToolMode.SNIP,
                enter = expandVertically(
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(tween(150)),
                exit = shrinkVertically(
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeOut(tween(120))
            ) {
                capturedSnippet?.let { clip ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 5.dp)
                    ) {
                        HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(bottom = 5.dp))
                        CapturedSnippetPasteRow(
                            capturedSnippet = clip,
                            isPlaceSnippetMode = isPlaceSnippetMode,
                            onPaste = onPasteCapturedSnippet,
                            onTogglePlaceMode = onTogglePlaceSnippetMode,
                            onClear = onClearCapturedSnippet
                        )
                    }
                }
            }

            // Expandable compact contextual sub-tray
            val showSubTray = toolMode == ReaderToolMode.HIGHLIGHT ||
                toolMode == ReaderToolMode.MASK ||
                toolMode == ReaderToolMode.SHAPE ||
                toolMode == ReaderToolMode.WAVEFORM ||
                toolMode == ReaderToolMode.PEN ||
                toolMode == ReaderToolMode.ERASER ||
                toolMode == ReaderToolMode.TEXT ||
                toolMode == ReaderToolMode.SNIP

            AnimatedVisibility(
                visible = showSubTray,
                enter = expandVertically(
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(tween(150)),
                exit = shrinkVertically(
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeOut(tween(120))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 5.dp)
                ) {
                    HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(bottom = 5.dp))

                    val subTrayKey = if (toolMode == ReaderToolMode.ERASER) ReaderToolMode.PEN else toolMode
                    AnimatedContent(
                        targetState = subTrayKey,
                        transitionSpec = {
                            (fadeIn(tween(140)) + slideInVertically { it / 8 })
                                .togetherWith(fadeOut(tween(100)))
                                .using(SizeTransform(clip = false))
                        },
                        label = "tool_sub_tray"
                    ) { activeTool ->
                        when (activeTool) {
                            ReaderToolMode.HIGHLIGHT -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    HighlightColor.entries.forEach { swatch ->
                                        val isSelected = swatch == selectedHighlightColor
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .clickable { onSelectHighlightColor(swatch) }
                                                .testTag("swatch_${swatch.key}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(swatch.swatch)
                                                    .then(
                                                        if (isSelected) {
                                                            Modifier.border(2.dp, palette.inkPrimary, CircleShape)
                                                        } else {
                                                            Modifier.border(1.dp, palette.hairline, CircleShape)
                                                        }
                                                    )
                                            )
                                        }
                                    }
                                }
                            }

                            ReaderToolMode.MASK -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.mask_tray_hint),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 6.dp)
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = if (hasSelectedMask) {
                                                MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                                            } else {
                                                palette.card
                                            },
                                            contentColor = if (hasSelectedMask) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                palette.inkMuted.copy(alpha = 0.45f)
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable(enabled = hasSelectedMask, onClick = onDeleteSelectedMask)
                                                .testTag("mask_tray_delete_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = stringResource(R.string.mask_delete),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = stringResource(R.string.action_delete),
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                        }

                                        Surface(
                                            color = palette.card,
                                            contentColor = if (canUndoMask) palette.inkPrimary else palette.inkMuted.copy(alpha = 0.45f),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable(enabled = canUndoMask, onClick = onUndoMask)
                                                .testTag("mask_undo_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Outlined.Undo,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = stringResource(R.string.tool_undo),
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            ReaderToolMode.SHAPE -> {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ShapeType.entries.forEach { type ->
                                            val selected = type == selectedShapeType
                                            Surface(
                                                color = if (selected) palette.accent else palette.card,
                                                contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else palette.inkPrimary,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { onSelectShapeType(type) }
                                                    .testTag("shape_type_${type.key}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = type.icon(),
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = type.label,
                                                        style = MaterialTheme.typography.labelMedium
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    PenColorRow(
                                        selectedColor = selectedShapeColor,
                                        onSelectColor = onSelectShapeColor,
                                        tagPrefix = "shape_color"
                                    )
                                }
                            }

                            ReaderToolMode.PEN -> {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    PenColorRow(
                                        selectedColor = if (isPenEraserActive) null else selectedPenColor,
                                        onSelectColor = onSelectPenColor,
                                        tagPrefix = "pen_color"
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            PenStrokeSize.entries.forEach { size ->
                                                val selected = !isPenEraserActive && size == selectedPenSize
                                                Surface(
                                                    color = if (selected) palette.accent else palette.card,
                                                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else palette.inkPrimary,
                                                    shape = CircleShape,
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .clickable { onSelectPenSize(size) }
                                                        .testTag("pen_size_${size.key}")
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(size.previewDotDp.dp)
                                                                .clip(CircleShape)
                                                                .background(
                                                                    if (selected) MaterialTheme.colorScheme.onPrimary else palette.inkPrimary
                                                                )
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Surface(
                                            color = palette.card,
                                            contentColor = if (canUndoPen) palette.inkPrimary else palette.inkMuted.copy(alpha = 0.45f),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable(enabled = canUndoPen, onClick = onUndoPen)
                                                .testTag("pen_undo_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Outlined.Undo,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = stringResource(R.string.tool_undo),
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            ReaderToolMode.TEXT -> {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    PenColorRow(
                                        selectedColor = selectedTextColor,
                                        onSelectColor = onSelectTextColor,
                                        tagPrefix = "text_color"
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextSizePreset.entries.forEach { preset ->
                                            val selected = preset == selectedTextSize
                                            Surface(
                                                color = if (selected) palette.accent else palette.card,
                                                contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else palette.inkPrimary,
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onSelectTextSize(preset) }
                                                    .testTag("text_size_${preset.key}")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                                ) {
                                                    Text(
                                                        text = preset.label,
                                                        style = MaterialTheme.typography.labelMedium
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            ReaderToolMode.SNIP -> {
                                CapturedSnippetPasteRow(
                                    capturedSnippet = capturedSnippet,
                                    isPlaceSnippetMode = isPlaceSnippetMode,
                                    onPaste = onPasteCapturedSnippet,
                                    onTogglePlaceMode = onTogglePlaceSnippetMode,
                                    onClear = onClearCapturedSnippet
                                )
                            }

                            ReaderToolMode.WAVEFORM -> {
                                WaveformSubTray(
                                    selectedType = selectedWaveformType,
                                    amplitude = waveformAmplitude,
                                    cycles = waveformCycles,
                                    phaseDegrees = waveformPhaseDegrees,
                                    color = waveformColor,
                                    strokeSize = waveformStrokeSize,
                                    lineStyle = waveformLineStyle,
                                    showAxes = waveformShowAxes,
                                    selectedWaveform = selectedWaveform,
                                    activeSeriesIndex = activeWaveformSeriesIndex,
                                    onSelectType = onSelectWaveformType,
                                    onAmplitudeChange = onSetWaveformAmplitude,
                                    onCyclesChange = onSetWaveformCycles,
                                    onPhaseChange = onSetWaveformPhase,
                                    onSelectColor = onSelectWaveformColor,
                                    onSelectStrokeSize = onSelectWaveformStrokeSize,
                                    onToggleLineStyle = onToggleWaveformLineStyle,
                                    onToggleShowAxes = onToggleWaveformShowAxes,
                                    onPlace = onPlaceWaveform,
                                    onSelectSeries = onSelectWaveformSeries,
                                    onAddWaveToAxis = onAddWaveToAxis,
                                    onToggleSeriesVisibility = onToggleWaveformSeriesVisibility,
                                    onDeleteSeries = onDeleteWaveformSeries,
                                    onInputFocusChanged = onWaveformInputFocusChanged
                                )
                            }

                            else -> Unit
                        }
                    }
                }
            }

            // Compact main tool pill row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
            ) {
                ToolModeChip(
                    label = stringResource(R.string.tool_read),
                    icon = Icons.Outlined.ChromeReaderMode,
                    selected = toolMode == ReaderToolMode.READ,
                    onClick = { onSelectToolMode(ReaderToolMode.READ) },
                    testTag = "tool_mode_read"
                )
                ToolModeChip(
                    label = stringResource(R.string.tool_snip),
                    icon = Icons.Outlined.ContentCut,
                    selected = toolMode == ReaderToolMode.SNIP,
                    onClick = { onSelectToolMode(ReaderToolMode.SNIP) },
                    testTag = "tool_mode_snip"
                )
                ToolModeChip(
                    label = stringResource(R.string.tool_highlight),
                    icon = Icons.Outlined.BorderColor,
                    selected = toolMode == ReaderToolMode.HIGHLIGHT,
                    onClick = { onSelectToolMode(ReaderToolMode.HIGHLIGHT) },
                    testTag = "tool_mode_highlight"
                )
                ToolModeChip(
                    label = stringResource(R.string.tool_mask),
                    icon = Icons.Outlined.VisibilityOff,
                    selected = toolMode == ReaderToolMode.MASK,
                    onClick = { onSelectToolMode(ReaderToolMode.MASK) },
                    testTag = "tool_mode_mask"
                )
                ToolModeChip(
                    label = stringResource(R.string.tool_shape),
                    icon = Icons.Outlined.Category,
                    selected = toolMode == ReaderToolMode.SHAPE,
                    onClick = { onSelectToolMode(ReaderToolMode.SHAPE) },
                    testTag = "tool_mode_shape"
                )
                ToolModeChip(
                    label = stringResource(R.string.tool_waveform),
                    icon = Icons.Outlined.Waves,
                    selected = toolMode == ReaderToolMode.WAVEFORM,
                    onClick = { onSelectToolMode(ReaderToolMode.WAVEFORM) },
                    testTag = "tool_mode_waveform"
                )
                ToolModeChip(
                    label = stringResource(R.string.tool_pen),
                    icon = Icons.Outlined.Draw,
                    selected = toolMode == ReaderToolMode.PEN,
                    onClick = { onSelectToolMode(ReaderToolMode.PEN) },
                    testTag = "tool_mode_pen"
                )
                ToolModeChip(
                    label = stringResource(R.string.tool_eraser),
                    icon = Icons.Outlined.AutoFixNormal,
                    selected = toolMode == ReaderToolMode.ERASER,
                    onClick = { onSelectToolMode(ReaderToolMode.ERASER) },
                    testTag = "tool_mode_eraser"
                )
                ToolModeChip(
                    label = stringResource(R.string.tool_text),
                    icon = Icons.Outlined.TextFields,
                    selected = toolMode == ReaderToolMode.TEXT,
                    onClick = { onSelectToolMode(ReaderToolMode.TEXT) },
                    testTag = "tool_mode_text"
                )
                ToolModeChip(
                    label = stringResource(R.string.tool_pin_note),
                    icon = Icons.Outlined.PushPin,
                    selected = toolMode == ReaderToolMode.PIN_NOTE,
                    onClick = { onSelectToolMode(ReaderToolMode.PIN_NOTE) },
                    testTag = "tool_mode_pin_note"
                )
            }
        }
    }
}

@Composable
private fun WaveformSubTray(
    selectedType: WaveformType,
    amplitude: Float,
    cycles: Float,
    phaseDegrees: Float,
    color: PenColor,
    strokeSize: PenStrokeSize,
    lineStyle: WaveformLineStyle,
    showAxes: Boolean,
    selectedWaveform: WaveformEntity?,
    activeSeriesIndex: Int,
    onSelectType: (WaveformType) -> Unit,
    onAmplitudeChange: (Float) -> Unit,
    onCyclesChange: (Float) -> Unit,
    onPhaseChange: (Float) -> Unit,
    onSelectColor: (PenColor) -> Unit,
    onSelectStrokeSize: (PenStrokeSize) -> Unit,
    onToggleLineStyle: () -> Unit,
    onToggleShowAxes: () -> Unit,
    onPlace: () -> Unit,
    onSelectSeries: (Int) -> Unit,
    onAddWaveToAxis: () -> Unit,
    onToggleSeriesVisibility: (Int) -> Unit,
    onDeleteSeries: (Int) -> Unit,
    onInputFocusChanged: (Boolean) -> Unit
) {
    val palette = LocalBookReaderColors.current
    val previewScratchPath = remember { Path() }
    val chipScratchPath = remember { Path() }
    val axisSeries = remember(selectedWaveform) {
        selectedWaveform?.resolvedSeries().orEmpty()
    }
    val safeActiveIndex = if (axisSeries.isNotEmpty()) {
        activeSeriesIndex.coerceIn(0, axisSeries.lastIndex)
    } else {
        0
    }
    val inputSyncKey = "${selectedWaveform?.id ?: -1L}:$safeActiveIndex"

    DisposableEffect(Unit) {
        onDispose { onInputFocusChanged(false) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("waveform_sub_tray"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Row 1: Live vector waveform preview (all waves on selected axis or current draft) + Style + Axes + Place
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.card)
                    .border(1.dp, palette.hairline, RoundedCornerShape(10.dp))
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .testTag("waveform_live_preview")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (axisSeries.isNotEmpty()) {
                        drawWaveformAxisVector(
                            series = axisSeries,
                            showAxes = showAxes,
                            axisColor = palette.inkMuted.copy(alpha = 0.65f),
                            left = 0f,
                            top = 0f,
                            width = size.width,
                            height = size.height,
                            strokePxForSeries = { s ->
                                val preset = PenStrokeSize.entries.minByOrNull {
                                    abs(it.normalizedWidth - s.strokeWidthNorm)
                                } ?: PenStrokeSize.MEDIUM
                                when (preset) {
                                    PenStrokeSize.FINE -> 1.5.dp.toPx()
                                    PenStrokeSize.MEDIUM -> 2.2.dp.toPx()
                                    PenStrokeSize.BOLD -> 3.0.dp.toPx()
                                }
                            },
                            scratchPath = previewScratchPath,
                            smoothSamples = 120
                        )
                    } else {
                        val strokePx = when (strokeSize) {
                            PenStrokeSize.FINE -> 1.6.dp.toPx()
                            PenStrokeSize.MEDIUM -> 2.3.dp.toPx()
                            PenStrokeSize.BOLD -> 3.2.dp.toPx()
                        }
                        drawWaveformVector(
                            type = selectedType,
                            cycles = cycles,
                            phaseDegrees = phaseDegrees,
                            amplitude = amplitude,
                            color = color.color,
                            strokeWidthPx = strokePx,
                            lineStyle = lineStyle,
                            showAxes = showAxes,
                            axisColor = palette.inkMuted.copy(alpha = 0.65f),
                            left = 0f,
                            top = 0f,
                            width = size.width,
                            height = size.height,
                            scratchPath = previewScratchPath,
                            smoothSamples = 120
                        )
                    }
                }
            }

            // Solid / Dashed line style toggle
            Surface(
                color = if (lineStyle == WaveformLineStyle.DASHED) palette.accent.copy(alpha = 0.16f) else palette.card,
                contentColor = if (lineStyle == WaveformLineStyle.DASHED) palette.accent else palette.inkPrimary,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .border(
                        width = 1.dp,
                        color = if (lineStyle == WaveformLineStyle.DASHED) palette.accent else palette.hairline,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleLineStyle)
                    .testTag("waveform_style_toggle")
            ) {
                Text(
                    text = stringResource(
                        if (lineStyle == WaveformLineStyle.DASHED) R.string.waveform_style_dashed else R.string.waveform_style_solid
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                )
            }

            // Show/Hide X & Y reference axes toggle
            Surface(
                color = if (showAxes) palette.accent.copy(alpha = 0.16f) else palette.card,
                contentColor = if (showAxes) palette.accent else palette.inkMuted,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .border(
                        width = 1.dp,
                        color = if (showAxes) palette.accent else palette.hairline,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleShowAxes)
                    .testTag("waveform_axes_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.GridOn,
                        contentDescription = stringResource(R.string.waveform_axes_label),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = stringResource(R.string.waveform_axes_label),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            // Place new axis directly into visible viewport center
            Surface(
                color = palette.accent,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onPlace)
                    .testTag("waveform_place_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.waveform_place_action),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        // Row 2 (when an axis container is selected): "+ Add Wave to Axis" + individual wave pills with visibility & delete
        if (selectedWaveform != null && axisSeries.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("waveform_axis_series_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = palette.accent.copy(alpha = 0.14f),
                    contentColor = palette.accent,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .border(1.dp, palette.accent.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onAddWaveToAxis)
                        .testTag("waveform_add_to_axis_button")
                ) {
                    Text(
                        text = stringResource(R.string.waveform_add_to_axis),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)
                    )
                }

                axisSeries.forEachIndexed { index, seriesItem ->
                    val isSelectedSeries = index == safeActiveIndex
                    val waveColor = PenColor.fromKey(seriesItem.colorKey).color
                    val waveShortName = WaveformType.fromKey(seriesItem.waveformType).shortLabel
                    val itemBg = if (isSelectedSeries) {
                        palette.accent.copy(alpha = 0.14f)
                    } else {
                        palette.card
                    }
                    val itemBorder = if (isSelectedSeries) palette.accent else palette.hairline

                    Surface(
                        color = itemBg,
                        contentColor = if (seriesItem.isVisible) palette.inkPrimary else palette.inkMuted,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .border(
                                width = if (isSelectedSeries) 1.5.dp else 1.dp,
                                color = itemBorder,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectSeries(index) }
                            .testTag("waveform_series_item_$index")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (seriesItem.isVisible) waveColor else waveColor.copy(alpha = 0.3f)
                                    )
                            )
                            Text(
                                text = "${stringResource(R.string.waveform_wave_item_label, index + 1)} · $waveShortName",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelectedSeries) palette.accent else if (seriesItem.isVisible) palette.inkPrimary else palette.inkMuted,
                                maxLines = 1
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .clickable { onToggleSeriesVisibility(index) }
                                    .testTag("waveform_series_vis_$index")
                            ) {
                                Icon(
                                    imageVector = if (seriesItem.isVisible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                    contentDescription = stringResource(R.string.waveform_toggle_visibility),
                                    tint = if (seriesItem.isVisible) palette.inkPrimary else palette.inkMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            if (axisSeries.size > 1) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .clickable { onDeleteSeries(index) }
                                        .testTag("waveform_series_delete_$index")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.waveform_remove_wave),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Row 3: Waveform preset picker (Sine, Cosine, Triangle, Square, Sawtooth, Half-Rect, Full-Rect)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WaveformType.entries.forEach { preset ->
                val isSelected = preset == selectedType
                val fgColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else palette.inkPrimary
                Surface(
                    color = if (isSelected) palette.accent else palette.card,
                    contentColor = fgColor,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectType(preset) }
                        .testTag("waveform_preset_${preset.key}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Canvas(modifier = Modifier.size(width = 20.dp, height = 13.dp)) {
                            drawWaveformVector(
                                type = preset,
                                cycles = 1.5f,
                                phaseDegrees = 0f,
                                amplitude = 0.88f,
                                color = fgColor,
                                strokeWidthPx = 1.4.dp.toPx(),
                                lineStyle = WaveformLineStyle.SOLID,
                                showAxes = false,
                                axisColor = fgColor.copy(alpha = 0.3f),
                                left = 0f,
                                top = 0f,
                                width = size.width,
                                height = size.height,
                                scratchPath = chipScratchPath,
                                smoothSamples = 36
                            )
                        }
                        Text(
                            text = preset.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Row 4: Exact numeric inputs for Amplitude (0–100%), Cycles (1–6, decimals allowed), Phase (0–360°)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WaveformNumericField(
                label = stringResource(R.string.waveform_amp_label),
                value = clampWaveformAmplitudePercent(amplitude * 100f),
                minValue = WAVEFORM_MIN_AMPLITUDE_PCT,
                maxValue = WAVEFORM_MAX_AMPLITUDE_PCT,
                allowDecimal = false,
                unitSuffix = "%",
                syncKey = inputSyncKey,
                onCommitValue = { pct -> onAmplitudeChange(clampWaveformAmplitudePercent(pct) / 100f) },
                onFocusChanged = onInputFocusChanged,
                testTag = "waveform_input_amp",
                modifier = Modifier.weight(1f)
            )
            WaveformNumericField(
                label = stringResource(R.string.waveform_cycles_label),
                value = clampWaveformCycles(cycles),
                minValue = WAVEFORM_MIN_CYCLES,
                maxValue = WAVEFORM_MAX_CYCLES,
                allowDecimal = true,
                unitSuffix = "",
                syncKey = inputSyncKey,
                onCommitValue = { cyc -> onCyclesChange(clampWaveformCycles(cyc)) },
                onFocusChanged = onInputFocusChanged,
                testTag = "waveform_input_cycles",
                modifier = Modifier.weight(1f)
            )
            WaveformNumericField(
                label = stringResource(R.string.waveform_phase_label),
                value = clampWaveformPhaseDegrees(phaseDegrees),
                minValue = WAVEFORM_MIN_PHASE_DEG,
                maxValue = WAVEFORM_MAX_PHASE_DEG,
                allowDecimal = false,
                unitSuffix = "°",
                syncKey = inputSyncKey,
                onCommitValue = { deg -> onPhaseChange(clampWaveformPhaseDegrees(deg)) },
                onFocusChanged = onInputFocusChanged,
                testTag = "waveform_input_phase",
                modifier = Modifier.weight(1f)
            )
        }

        // Row 5: Subtle maximum limits note directly beneath the numeric input fields
        Text(
            text = stringResource(R.string.waveform_limits_note),
            style = MaterialTheme.typography.labelSmall,
            color = palette.inkMuted,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("waveform_limits_note")
        )

        // Row 6: Line Color Swatches + Stroke Thickness Dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                PenColorRow(
                    selectedColor = color,
                    onSelectColor = onSelectColor,
                    tagPrefix = "waveform_color"
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PenStrokeSize.entries.forEach { size ->
                    val selected = size == strokeSize
                    Surface(
                        color = if (selected) palette.accent else palette.card,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else palette.inkPrimary,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable { onSelectStrokeSize(size) }
                            .testTag("waveform_stroke_${size.key}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .size(size.previewDotDp.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.onPrimary else palette.inkPrimary
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WaveformNumericField(
    label: String,
    value: Float,
    minValue: Float,
    maxValue: Float,
    allowDecimal: Boolean,
    unitSuffix: String,
    syncKey: String,
    onCommitValue: (Float) -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalBookReaderColors.current
    val focusManager = LocalFocusManager.current
    val decimals = if (allowDecimal) 2 else 0
    var isFocused by remember { mutableStateOf(false) }
    var textValue by remember(syncKey) {
        mutableStateOf(formatWaveformNumber(value.coerceIn(minValue, maxValue), decimals))
    }

    LaunchedEffect(value, syncKey, isFocused) {
        if (!isFocused) {
            textValue = formatWaveformNumber(value.coerceIn(minValue, maxValue), decimals)
        }
    }

    fun finalizeInput() {
        val parsed = textValue.toFloatOrNull()
        val finalVal = if (parsed == null) {
            value.coerceIn(minValue, maxValue)
        } else {
            parsed.coerceIn(minValue, maxValue)
        }
        textValue = formatWaveformNumber(finalVal, decimals)
        onCommitValue(finalVal)
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Surface(
            color = palette.card,
            shape = RoundedCornerShape(9.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .border(
                    width = if (isFocused) 1.5.dp else 1.dp,
                    color = if (isFocused) palette.accent else palette.hairline,
                    shape = RoundedCornerShape(9.dp)
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = textValue,
                    onValueChange = { raw ->
                        val sanitized = sanitizeWaveformNumericText(
                            raw = raw,
                            allowDecimal = allowDecimal,
                            maxValue = maxValue,
                            maxDecimals = 2
                        )
                        textValue = sanitized
                        val parsed = sanitized.toFloatOrNull()
                        if (parsed != null && parsed >= minValue) {
                            onCommitValue(parsed.coerceIn(minValue, maxValue))
                        }
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.labelLarge.copy(
                        color = palette.inkPrimary
                    ),
                    cursorBrush = SolidColor(palette.accent),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (allowDecimal) KeyboardType.Decimal else KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            finalizeInput()
                            focusManager.clearFocus()
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { state ->
                            val nowFocused = state.isFocused
                            if (isFocused && !nowFocused) {
                                finalizeInput()
                            }
                            isFocused = nowFocused
                            onFocusChanged(nowFocused)
                        }
                        .testTag(testTag)
                )
                if (unitSuffix.isNotEmpty()) {
                    Text(
                        text = unitSuffix,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun CapturedSnippetPasteRow(
    capturedSnippet: CapturedSnippet?,
    isPlaceSnippetMode: Boolean,
    onPaste: () -> Unit,
    onTogglePlaceMode: () -> Unit,
    onClear: () -> Unit
) {
    val palette = LocalBookReaderColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (capturedSnippet != null) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.card)
                    .border(1.dp, palette.accent, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = capturedSnippet.imageBitmap,
                    contentDescription = stringResource(R.string.tool_snip),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Text(
            text = if (capturedSnippet != null) {
                stringResource(R.string.snip_tray_ready_hint)
            } else {
                stringResource(R.string.snip_tray_empty_hint)
            },
            style = MaterialTheme.typography.labelSmall,
            color = palette.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        // Tap-to-Place mode toggle button
        Surface(
            color = when {
                capturedSnippet == null -> palette.card
                isPlaceSnippetMode -> palette.accent
                else -> palette.card
            },
            contentColor = when {
                capturedSnippet == null -> palette.inkMuted.copy(alpha = 0.45f)
                isPlaceSnippetMode -> MaterialTheme.colorScheme.onPrimary
                else -> palette.inkPrimary
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .border(
                    width = 1.dp,
                    color = if (isPlaceSnippetMode && capturedSnippet != null) palette.accent else palette.hairline,
                    shape = RoundedCornerShape(10.dp)
                )
                .clip(RoundedCornerShape(10.dp))
                .clickable(
                    enabled = capturedSnippet != null,
                    onClick = onTogglePlaceMode
                )
                .testTag("snip_place_mode_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.TouchApp,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(R.string.snip_place_action),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        // Smart viewport-center Paste button (also bound to Ctrl+V)
        Surface(
            color = if (capturedSnippet != null) palette.accent else palette.card,
            contentColor = if (capturedSnippet != null) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                palette.inkMuted.copy(alpha = 0.45f)
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(
                    enabled = capturedSnippet != null,
                    onClick = onPaste
                )
                .testTag("snip_paste_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentPaste,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(R.string.snip_paste_action),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        if (capturedSnippet != null) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(palette.card)
                    .clickable(onClick = onClear)
                    .testTag("snip_clear_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.snip_clear_clipboard),
                    tint = palette.inkMuted,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun PenColorRow(
    selectedColor: PenColor?,
    onSelectColor: (PenColor) -> Unit,
    tagPrefix: String
) {
    val palette = LocalBookReaderColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PenColor.entries.forEach { swatch ->
            val isSelected = swatch == selectedColor
            val swatchScale by animateFloatAsState(
                targetValue = if (isSelected) 1.15f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "swatch_scale"
            )
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable { onSelectColor(swatch) }
                    .testTag("${tagPrefix}_${swatch.key}"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(17.dp)
                        .graphicsLayer {
                            scaleX = swatchScale
                            scaleY = swatchScale
                        }
                        .clip(CircleShape)
                        .background(swatch.color)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) palette.accent else palette.hairline,
                            shape = CircleShape
                        )
                )
            }
        }
    }
}

@Composable
private fun ToolModeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = LocalBookReaderColors.current
    val containerColor by animateColorAsState(
        targetValue = if (selected) palette.accent else palette.card,
        animationSpec = tween(durationMillis = 150),
        label = "chip_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else palette.inkPrimary,
        animationSpec = tween(durationMillis = 150),
        label = "chip_fg"
    )
    val chipScale by animateFloatAsState(
        targetValue = if (selected) 1.03f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "chip_scale"
    )
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .graphicsLayer {
                scaleX = chipScale
                scaleY = chipScale
            }
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
private fun MissingPdfRecoveryView(
    message: String,
    onRelocate: () -> Unit,
    onBackToShelf: () -> Unit
) {
    val palette = LocalBookReaderColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp)
            .widthIn(max = 420.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.error_pdf_missing_title),
            style = MaterialTheme.typography.headlineMedium,
            color = palette.inkPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.error_pdf_missing_body),
            style = MaterialTheme.typography.bodyLarge,
            color = palette.inkMuted,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.labelSmall,
            color = palette.inkMuted,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onRelocate,
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.accent,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("relocate_pdf_button")
        ) {
            Text(text = stringResource(R.string.action_relocate_pdf))
        }
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(
            onClick = onBackToShelf,
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Text(
                text = stringResource(R.string.action_back),
                color = palette.inkPrimary
            )
        }
    }
}

internal data class VisiblePageSlotMetrics(
    val index: Int,
    val offset: Int,
    val size: Int
)

internal data class ViewportPasteTarget(
    val pageIndex: Int,
    val displayCenterX: Float,
    val displayCenterY: Float
)

internal fun computeViewportCenterPasteTarget(
    visibleItems: List<VisiblePageSlotMetrics>,
    viewportStartOffset: Int,
    viewportEndOffset: Int,
    fallbackPageIndex: Int,
    isHorizontal: Boolean,
    reverseLayout: Boolean
): ViewportPasteTarget {
    if (visibleItems.isEmpty()) {
        return ViewportPasteTarget(
            pageIndex = fallbackPageIndex.coerceAtLeast(0),
            displayCenterX = 0.5f,
            displayCenterY = 0.5f
        )
    }
    val viewportCenter = (viewportStartOffset + viewportEndOffset) * 0.5f
    val targetItem = visibleItems.firstOrNull { item ->
        viewportCenter >= item.offset && viewportCenter <= item.offset + item.size
    } ?: visibleItems.minByOrNull { item ->
        abs((item.offset + item.size * 0.5f) - viewportCenter)
    } ?: visibleItems.first()

    val safeSize = targetItem.size.coerceAtLeast(1).toFloat()
    val rawFrac = ((viewportCenter - targetItem.offset) / safeSize).coerceIn(0.08f, 0.92f)
    val orientedFrac = if (reverseLayout) 1f - rawFrac else rawFrac
    return if (isHorizontal) {
        ViewportPasteTarget(
            pageIndex = targetItem.index,
            displayCenterX = orientedFrac,
            displayCenterY = 0.5f
        )
    } else {
        ViewportPasteTarget(
            pageIndex = targetItem.index,
            displayCenterX = 0.5f,
            displayCenterY = orientedFrac
        )
    }
}

internal class ZoomableListController {
    internal var onToggleDoubleTap: ((Offset?) -> Unit)? = null

    fun toggleDoubleTapZoom(focalInContainer: Offset?) {
        onToggleDoubleTap?.invoke(focalInContainer)
    }
}

private val OffsetVectorConverter: TwoWayConverter<Offset, AnimationVector2D> = TwoWayConverter(
    convertToVector = { AnimationVector2D(it.x, it.y) },
    convertFromVector = { Offset(it.v1, it.v2) }
)

/**
 * Single GPU-accelerated zoom & pan viewport wrapping the entire LazyColumn / LazyRow.
 *
 * - Scales the entire page strip uniformly via one graphicsLayer so pages NEVER overlap.
 * - Anchors both pinch-to-zoom and double-tap zoom to the exact focal point under the user's fingers.
 * - Routes main-axis pan & inertial fling directly into [LazyListState.dispatchRawDelta] (scaled by 1/zoom)
 *   with seamless edge overflow into translation so the very top of page 1 and bottom of the last page stay reachable.
 * - Supports smooth two-finger parallel scrolling in annotation modes without interfering with single-finger tools.
 */
@Composable
internal fun ZoomableListContainer(
    listState: LazyListState,
    isHorizontal: Boolean,
    reverseLayout: Boolean,
    zoomScaleFlow: StateFlow<Float>,
    pinchZoomEnabled: Boolean,
    singleFingerPanEnabled: Boolean,
    controller: ZoomableListController,
    onZoomCommitted: (Float) -> Unit,
    onZoomedChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var zoom by remember { mutableFloatStateOf(zoomScaleFlow.value.coerceIn(0.5f, 3.0f)) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var isGestureActive by remember { mutableStateOf(false) }
    var snapNextZoom by remember { mutableStateOf(false) }
    var flingJob by remember { mutableStateOf<Job?>(null) }

    val pinchZoomEnabledState = rememberUpdatedState(pinchZoomEnabled)
    val singleFingerPanEnabledState = rememberUpdatedState(singleFingerPanEnabled)
    val onZoomCommittedState = rememberUpdatedState(onZoomCommitted)
    val onZoomedChangedState = rememberUpdatedState(onZoomedChanged)

    fun maxPanFor(scale: Float): Pair<Float, Float> {
        val w = containerSize.width.toFloat()
        val h = containerSize.height.toFloat()
        val maxX = (w * (scale - 1f) * 0.5f).coerceAtLeast(0f)
        val maxY = (h * (scale - 1f) * 0.5f).coerceAtLeast(0f)
        return maxX to maxY
    }

    /**
     * Applies a desired screen-space translation delta (dx, dy) at [scale].
     * Cross-axis is clamped to viewport overhang; main-axis scrolls [listState] first
     * and absorbs any edge overflow into [panOffset].
     */
    fun applyScreenPanDelta(dx: Float, dy: Float, scale: Float) {
        val (maxX, maxY) = maxPanFor(scale)
        val safeScale = scale.coerceAtLeast(0.25f)
        if (isHorizontal) {
            val newPanY = (panOffset.y + dy).coerceIn(-maxY, maxY)
            val targetPanX = panOffset.x + dx
            val rawListDelta = if (reverseLayout) targetPanX / safeScale else -targetPanX / safeScale
            val consumedRaw = if (abs(rawListDelta) > 0.05f) listState.dispatchRawDelta(rawListDelta) else 0f
            val accomplishedScreenX = if (reverseLayout) consumedRaw * safeScale else -consumedRaw * safeScale
            val remainderX = (targetPanX - accomplishedScreenX).coerceIn(-maxX, maxX)
            panOffset = Offset(x = remainderX, y = newPanY)
        } else {
            val newPanX = (panOffset.x + dx).coerceIn(-maxX, maxX)
            val targetPanY = panOffset.y + dy
            val rawListDelta = if (reverseLayout) targetPanY / safeScale else -targetPanY / safeScale
            val consumedRaw = if (abs(rawListDelta) > 0.05f) listState.dispatchRawDelta(rawListDelta) else 0f
            val accomplishedScreenY = if (reverseLayout) consumedRaw * safeScale else -consumedRaw * safeScale
            val remainderY = (targetPanY - accomplishedScreenY).coerceIn(-maxY, maxY)
            panOffset = Offset(x = newPanX, y = remainderY)
        }
    }

    /**
     * Updates zoom from [prevZoom] to [newZoom] while keeping the exact document point
     * at [focalInContainer] pinned under [focalInContainer] + [extraPan].
     */
    fun applyFocalZoom(
        prevZoom: Float,
        newZoom: Float,
        focalInContainer: Offset,
        extraPan: Offset = Offset.Zero
    ) {
        val safePrev = prevZoom.coerceAtLeast(0.25f)
        val ratio = newZoom / safePrev
        val centerX = containerSize.width * 0.5f
        val centerY = containerSize.height * 0.5f
        val relX = focalInContainer.x - centerX
        val relY = focalInContainer.y - centerY
        val desiredPanX = relX + extraPan.x - (relX - panOffset.x) * ratio
        val desiredPanY = relY + extraPan.y - (relY - panOffset.y) * ratio
        val dx = desiredPanX - panOffset.x
        val dy = desiredPanY - panOffset.y

        zoom = newZoom
        val wasZoomed = prevZoom > 1.02f
        val nowZoomed = newZoom > 1.02f
        if (wasZoomed != nowZoomed) {
            onZoomedChangedState.value(nowZoomed)
        }
        if (!nowZoomed) {
            // Still compensate main-axis scroll so zooming out stays on the exact paragraph
            val (maxX, maxY) = maxPanFor(newZoom)
            if (isHorizontal) {
                val targetPanX = panOffset.x + dx
                val rawListDelta = if (reverseLayout) targetPanX / newZoom else -targetPanX / newZoom
                if (abs(rawListDelta) > 0.05f) listState.dispatchRawDelta(rawListDelta)
                panOffset = Offset(0f, 0f.coerceIn(-maxY, maxY))
            } else {
                val targetPanY = panOffset.y + dy
                val rawListDelta = if (reverseLayout) targetPanY / newZoom else -targetPanY / newZoom
                if (abs(rawListDelta) > 0.05f) listState.dispatchRawDelta(rawListDelta)
                panOffset = Offset(0f.coerceIn(-maxX, maxX), 0f)
            }
        } else {
            applyScreenPanDelta(dx, dy, newZoom)
        }
    }

    // Wire double-tap focal zoom controller
    DisposableEffect(controller, containerSize, isHorizontal, reverseLayout) {
        controller.onToggleDoubleTap = { focalInContainer ->
            flingJob?.cancel()
            val prevZoom = zoom
            val targetZoom = if (prevZoom > 1.05f) 1f else 2f
            val focal = focalInContainer ?: Offset(containerSize.width * 0.5f, containerSize.height * 0.5f)
            snapNextZoom = true
            applyFocalZoom(prevZoom = prevZoom, newZoom = targetZoom, focalInContainer = focal)
            onZoomCommittedState.value(targetZoom)
        }
        onDispose {
            controller.onToggleDoubleTap = null
        }
    }

    // Sync external zoom changes (HUD +, -, Reset buttons)
    LaunchedEffect(zoomScaleFlow) {
        zoomScaleFlow.collect { target ->
            if (!isGestureActive && abs(zoom - target) > 0.01f) {
                flingJob?.cancel()
                val clamped = target.coerceIn(0.5f, 3.0f)
                val prevZoom = zoom
                snapNextZoom = false
                val center = Offset(containerSize.width * 0.5f, containerSize.height * 0.5f)
                applyFocalZoom(prevZoom = prevZoom, newZoom = clamped, focalInContainer = center)
            }
        }
    }

    val animatedZoom by animateFloatAsState(
        targetValue = zoom,
        animationSpec = if (isGestureActive || snapNextZoom) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "workspace_zoom"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .pointerInput(listState, isHorizontal, reverseLayout) {
                val touchSlopPx = viewConfiguration.touchSlop
                awaitEachGesture {
                    val firstDown = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    flingJob?.cancel()
                    var gestureLockedToZoom = false
                    var gestureLockedToTwoFingerScroll = false
                    var gestureLockedToSinglePan = false
                    var accumDx = 0f
                    var accumDy = 0f
                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(firstDown.uptimeMillis, firstDown.position)

                    try {
                        do {
                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                            val pressedChanges = event.changes.filter { it.pressed }
                            val pointerCount = pressedChanges.size

                            if (pointerCount >= 2) {
                                gestureLockedToSinglePan = false
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                val panMag = hypot(panChange.x, panChange.y)

                                if (!pinchZoomEnabledState.value) {
                                    // Two-finger parallel scroll in any annotation mode
                                    val screenDelta = if (isHorizontal) -panChange.x else -panChange.y
                                    val safeZ = zoom.coerceAtLeast(0.25f)
                                    val listDelta = (if (reverseLayout) -screenDelta else screenDelta) / safeZ
                                    if (abs(listDelta) > 0.2f) {
                                        listState.dispatchRawDelta(listDelta)
                                    }
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                } else {
                                    if (!gestureLockedToTwoFingerScroll && !gestureLockedToZoom) {
                                        if (zoom <= 1.02f && abs(zoomChange - 1f) < 0.022f && panMag > 3f) {
                                            gestureLockedToTwoFingerScroll = true
                                        } else if (abs(zoomChange - 1f) >= 0.022f || zoom > 1.02f) {
                                            gestureLockedToZoom = true
                                        }
                                    }
                                    if (gestureLockedToTwoFingerScroll) {
                                        val screenDelta = if (isHorizontal) -panChange.x else -panChange.y
                                        val listDelta = if (reverseLayout) -screenDelta else screenDelta
                                        if (abs(listDelta) > 0.2f) {
                                            listState.dispatchRawDelta(listDelta)
                                        }
                                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                                    } else if (gestureLockedToZoom) {
                                        isGestureActive = true
                                        val prevZoom = zoom
                                        val newZoom = (prevZoom * zoomChange).coerceIn(0.5f, 3.0f)
                                        val rawCentroid = event.calculateCentroid(useCurrent = false)
                                        val focal = if (rawCentroid != Offset.Unspecified) {
                                            rawCentroid
                                        } else {
                                            Offset(containerSize.width * 0.5f, containerSize.height * 0.5f)
                                        }
                                        applyFocalZoom(
                                            prevZoom = prevZoom,
                                            newZoom = newZoom,
                                            focalInContainer = focal,
                                            extraPan = panChange
                                        )
                                        onZoomCommittedState.value(newZoom)
                                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                                    }
                                }
                            } else if (pointerCount == 1) {
                                if (gestureLockedToZoom || gestureLockedToTwoFingerScroll) {
                                    // Absorb trailing single-finger motion while lifting fingers after a pinch/2-finger gesture
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                } else if (zoom > 1.02f && singleFingerPanEnabledState.value) {
                                    val change = pressedChanges.first()
                                    val delta = change.position - change.previousPosition
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    if (!gestureLockedToSinglePan) {
                                        accumDx += delta.x
                                        accumDy += delta.y
                                        if (hypot(accumDx, accumDy) >= touchSlopPx) {
                                            gestureLockedToSinglePan = true
                                            isGestureActive = true
                                            applyScreenPanDelta(accumDx, accumDy, zoom)
                                            change.consume()
                                        }
                                    } else {
                                        applyScreenPanDelta(delta.x, delta.y, zoom)
                                        change.consume()
                                    }
                                }
                            }
                        } while (event.changes.any { it.pressed })

                        // Launch smooth inertial fling after a single-finger zoomed pan
                        if (gestureLockedToSinglePan && zoom > 1.02f) {
                            val vel = velocityTracker.calculateVelocity()
                            if (hypot(vel.x, vel.y) > 80f) {
                                val startScale = zoom
                                flingJob = scope.launch {
                                    var lastPos = Offset.Zero
                                    AnimationState(
                                        typeConverter = OffsetVectorConverter,
                                        initialValue = Offset.Zero,
                                        initialVelocity = Offset(vel.x, vel.y)
                                    ).animateDecay(
                                        animationSpec = exponentialDecay(frictionMultiplier = 1.6f)
                                    ) {
                                        val step = value - lastPos
                                        lastPos = value
                                        applyScreenPanDelta(step.x, step.y, startScale)
                                    }
                                }
                            }
                        }
                    } finally {
                        if (isGestureActive) {
                            isGestureActive = false
                            if (gestureLockedToZoom) {
                                onZoomedChangedState.value(zoom > 1.02f)
                                onZoomCommittedState.value(zoom)
                            }
                        }
                    }
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = animatedZoom
                    scaleY = animatedZoom
                    translationX = panOffset.x
                    translationY = panOffset.y
                    transformOrigin = TransformOrigin.Center
                }
        ) {
            content()
        }
    }
}
