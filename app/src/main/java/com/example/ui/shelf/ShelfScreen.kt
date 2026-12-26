package com.example.ui.shelf

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BorderColor
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.BookWithCounts
import com.example.data.preferences.WorkspaceMode
import com.example.ui.common.PdfDropTargetContainer
import com.example.ui.theme.LocalBookReaderColors
import com.example.ui.theme.ReaderThemeMode
import kotlinx.coroutines.launch

@Composable
fun ShelfScreen(
    viewModel: ShelfViewModel,
    onOpenBook: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingRemoveBook by viewModel.pendingRemoveBook.collectAsStateWithLifecycle()
    val palette = LocalBookReaderColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val invalidDropMsg = stringResource(R.string.drop_pdf_invalid)

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = remember { com.example.ui.common.OpenPersistablePdf() }
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.onPdfPicked(uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.openBookEvents.collect { uriString ->
            onOpenBook(uriString)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.errorMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    PdfDropTargetContainer(
        onPdfDropped = { droppedUri -> viewModel.onPdfPicked(droppedUri) },
        onInvalidDrop = {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(invalidDropMsg)
            }
        },
        modifier = Modifier
            .fillMaxSize()
            .testTag("shelf_drop_canvas")
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = palette.canvas,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.navigationBarsPadding()
                )
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .testTag("open_pdf_fab")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.shelf_open_pdf),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.canvas)
                    .padding(innerPadding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val readyState = uiState as? ShelfUiState.Ready
                    val booksCount = readyState?.books?.size ?: 0
                    val themeMode = readyState?.themeMode ?: ReaderThemeMode.SEPIA

                    ShelfTopHeader(
                        booksCount = booksCount,
                        themeMode = themeMode,
                        hasLibraryFolder = !readyState?.libraryFolderUri.isNullOrBlank(),
                        isScanningFolder = readyState?.isScanningFolder == true,
                        onRescanFolder = viewModel::rescanLibraryFolder,
                        onToggleTheme = viewModel::toggleThemeMode
                    )

                    HorizontalDivider(
                        color = palette.hairline,
                        thickness = 1.dp
                    )

                    when (val state = uiState) {
                        ShelfUiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = palette.accent)
                            }
                        }

                        is ShelfUiState.Ready -> {
                            if (state.isScanningFolder && state.books.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(color = palette.accent)
                                        Text(
                                            text = stringResource(R.string.welcome_scanning_folder),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.inkMuted
                                        )
                                    }
                                }
                            } else if (state.books.isEmpty()) {
                                ShelfEmptyState(
                                    workspaceMode = state.workspaceMode,
                                    hasLibraryFolder = !state.libraryFolderUri.isNullOrBlank(),
                                    onRescanFolder = viewModel::rescanLibraryFolder,
                                    onOpenPdf = { pdfPickerLauncher.launch(arrayOf("application/pdf")) }
                                )
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = 168.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 880.dp)
                                        .testTag("shelf_books_grid"),
                                    contentPadding = PaddingValues(
                                        start = 20.dp,
                                        end = 20.dp,
                                        top = 20.dp,
                                        bottom = 96.dp
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    items(
                                        items = state.books,
                                        key = { it.book.uriString }
                                    ) { item ->
                                        BookGridCard(
                                            item = item,
                                            onClick = { onOpenBook(item.book.uriString) },
                                            onRemoveClick = { viewModel.requestRemoveBook(item) }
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

    pendingRemoveBook?.let { target ->
        AlertDialog(
            onDismissRequest = viewModel::dismissRemoveDialog,
            containerColor = palette.surfaceElevated,
            titleContentColor = palette.inkPrimary,
            textContentColor = palette.inkMuted,
            title = {
                Text(
                    text = stringResource(R.string.shelf_remove_book_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.shelf_remove_book_body, target.book.title),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::confirmRemoveBook,
                    modifier = Modifier.testTag("confirm_remove_book")
                ) {
                    Text(
                        text = stringResource(R.string.action_remove),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissRemoveDialog,
                    modifier = Modifier.testTag("cancel_remove_book")
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = palette.inkPrimary
                    )
                }
            }
        )
    }
}

@Composable
private fun ShelfTopHeader(
    booksCount: Int,
    themeMode: ReaderThemeMode,
    hasLibraryFolder: Boolean,
    isScanningFolder: Boolean,
    onRescanFolder: () -> Unit,
    onToggleTheme: () -> Unit
) {
    val palette = LocalBookReaderColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 880.dp)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.shelf_title),
                style = MaterialTheme.typography.displaySmall,
                color = palette.inkPrimary
            )
            if (booksCount == 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.shelf_subtitle_empty),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.inkMuted
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasLibraryFolder) {
                Surface(
                    color = palette.surfaceElevated,
                    shape = CircleShape,
                    modifier = Modifier.border(1.dp, palette.hairline, CircleShape)
                ) {
                    IconButton(
                        onClick = onRescanFolder,
                        enabled = !isScanningFolder,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("shelf_rescan_button")
                    ) {
                        if (isScanningFolder) {
                            CircularProgressIndicator(
                                color = palette.accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = stringResource(R.string.shelf_rescan_folder),
                                tint = palette.inkPrimary
                            )
                        }
                    }
                }
            }

            Surface(
                color = palette.surfaceElevated,
                shape = CircleShape,
                modifier = Modifier.border(1.dp, palette.hairline, CircleShape)
            ) {
                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("shelf_theme_toggle")
                ) {
                    Icon(
                        imageVector = if (themeMode == ReaderThemeMode.SEPIA) {
                            Icons.Outlined.DarkMode
                        } else {
                            Icons.Outlined.LightMode
                        },
                        contentDescription = stringResource(R.string.action_toggle_theme),
                        tint = palette.inkPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun BookGridCard(
    item: BookWithCounts,
    onClick: () -> Unit,
    onRemoveClick: () -> Unit
) {
    val palette = LocalBookReaderColors.current
    val book = item.book
    val totalPages = book.pageCount.coerceAtLeast(1)
    val currentDisplayPage = (book.lastReadPage + 1).coerceIn(1, totalPages)
    val progress = (currentDisplayPage.toFloat() / totalPages.toFloat()).coerceIn(0f, 1f)
    val totalNotes = item.noteCount + item.shapeCount + item.penStrokeCount + item.textNoteCount + item.maskCount

    Surface(
        color = palette.surfaceElevated,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, palette.hairline, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("book_shelf_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(26.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(palette.accent)
                    )
                    if (book.isBuiltInSample) {
                        Surface(
                            color = palette.card,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "GUIDE",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onRemoveClick,
                    modifier = Modifier
                        .size(36.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("remove_book_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.action_remove),
                        tint = palette.inkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = book.title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.inkPrimary,
                maxLines = 3,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = palette.accent,
                    trackColor = palette.hairline
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$currentDisplayPage / $totalPages",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkMuted
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BorderColor,
                                contentDescription = null,
                                tint = palette.inkMuted,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${item.highlightCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkMuted
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.StickyNote2,
                                contentDescription = null,
                                tint = palette.inkMuted,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "$totalNotes",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShelfEmptyState(
    workspaceMode: WorkspaceMode?,
    hasLibraryFolder: Boolean,
    onRescanFolder: () -> Unit,
    onOpenPdf: () -> Unit
) {
    val palette = LocalBookReaderColors.current
    val isBlankWorkspace = workspaceMode == WorkspaceMode.EMPTY_WORKSPACE
    val titleRes = if (isBlankWorkspace) {
        R.string.shelf_empty_workspace_title
    } else {
        R.string.shelf_empty_title
    }
    val bodyRes = when {
        hasLibraryFolder -> R.string.shelf_folder_empty_body
        isBlankWorkspace -> R.string.shelf_empty_workspace_body
        else -> R.string.shelf_empty_body
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp)
            .widthIn(max = 420.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            color = palette.surfaceElevated,
            shape = CircleShape,
            modifier = Modifier
                .size(72.dp)
                .border(1.dp, palette.hairline, CircleShape)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isBlankWorkspace) Icons.Outlined.Inbox else Icons.Outlined.MenuBook,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.headlineMedium,
            color = palette.inkPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(bodyRes),
            style = MaterialTheme.typography.bodyLarge,
            color = palette.inkMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasLibraryFolder) {
                TextButton(
                    onClick = onRescanFolder,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("empty_rescan_folder_button")
                ) {
                    Text(
                        text = stringResource(R.string.shelf_rescan_folder),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.inkPrimary
                    )
                }
            }
            TextButton(
                onClick = onOpenPdf,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("empty_open_pdf_button")
            ) {
                Text(
                    text = stringResource(R.string.shelf_open_pdf),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accent
                )
            }
        }
    }
}
