package com.example.ui.welcome

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.BookReaderTheme
import com.example.ui.theme.LocalBookReaderColors
import com.example.ui.theme.ReaderThemeMode

/**
 * Privacy-first storage permission dialog presented before the main workspace loads on first launch.
 * Styled intentionally in the minimalist Sepia editorial palette.
 */
@Composable
fun WelcomeDialog(
    viewModel: WelcomeViewModel,
    allowDismiss: Boolean = false,
    onDismiss: () -> Unit = {},
    onCompletedLibraryFolder: () -> Unit,
    onOpenSpecificBook: (String) -> Unit,
    onCompletedEmptyWorkspace: () -> Unit
) {
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = androidx.compose.runtime.remember { com.example.ui.common.OpenPersistableTree() }
    ) { treeUri: Uri? ->
        if (treeUri != null) {
            viewModel.onFolderSelected(treeUri)
        }
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = androidx.compose.runtime.remember { com.example.ui.common.OpenPersistablePdf() }
    ) { pdfUri: Uri? ->
        if (pdfUri != null) {
            viewModel.onBookSelected(pdfUri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.navigationEvents.collect { event ->
            when (event) {
                WelcomeNavigationEvent.EnteredLibraryGrid -> onCompletedLibraryFolder()
                is WelcomeNavigationEvent.OpenSpecificBook -> onOpenSpecificBook(event.uriString)
                WelcomeNavigationEvent.EnteredEmptyWorkspace -> onCompletedEmptyWorkspace()
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.errorMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Minimalist warm Sepia theme regardless of current toggle
    BookReaderTheme(themeMode = ReaderThemeMode.SEPIA) {
        val palette = LocalBookReaderColors.current

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = palette.canvas,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.navigationBarsPadding()
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                palette.canvas,
                                palette.card.copy(alpha = 0.55f),
                                palette.canvas
                            )
                        )
                    )
                    .padding(innerPadding)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = palette.surfaceElevated,
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 24.dp)
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .border(1.dp, palette.hairline, RoundedCornerShape(24.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                color = palette.card,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.border(1.dp, palette.hairline, RoundedCornerShape(8.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.welcome_privacy_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent
                                    )
                                }
                            }

                            if (allowDismiss) {
                                TextButton(
                                    onClick = onDismiss,
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("welcome_cancel_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_cancel),
                                        color = palette.inkMuted
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.welcome_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.inkPrimary,
                                modifier = Modifier.testTag("welcome_title_text")
                            )
                            Text(
                                text = stringResource(R.string.welcome_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.inkMuted
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        WelcomeOptionButton(
                            title = stringResource(R.string.welcome_scan_folder_title),
                            badge = stringResource(R.string.welcome_scan_folder_badge),
                            description = stringResource(R.string.welcome_scan_folder_desc),
                            icon = Icons.Outlined.FolderOpen,
                            enabled = !isBusy,
                            onClick = { folderPickerLauncher.launch(null) },
                            testTag = "welcome_scan_folder_button"
                        )

                        WelcomeOptionButton(
                            title = stringResource(R.string.welcome_open_book_title),
                            badge = stringResource(R.string.welcome_open_book_badge),
                            description = stringResource(R.string.welcome_open_book_desc),
                            icon = Icons.Outlined.Description,
                            enabled = !isBusy,
                            onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                            testTag = "welcome_open_book_button"
                        )

                        WelcomeOptionButton(
                            title = stringResource(R.string.welcome_empty_workspace_title),
                            badge = stringResource(R.string.welcome_empty_workspace_badge),
                            description = stringResource(R.string.welcome_empty_workspace_desc),
                            icon = Icons.Outlined.Inbox,
                            enabled = !isBusy,
                            onClick = { viewModel.onEmptyWorkspaceSelected() },
                            testTag = "welcome_empty_workspace_button"
                        )

                        if (isBusy) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    color = palette.accent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.welcome_scanning_folder),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.inkMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeOptionButton(
    title: String,
    badge: String,
    description: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = LocalBookReaderColors.current

    Surface(
        color = palette.canvas,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .border(1.dp, palette.hairline, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                color = palette.card,
                shape = CircleShape,
                modifier = Modifier
                    .size(44.dp)
                    .border(1.dp, palette.hairline, CircleShape)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.inkPrimary,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        color = palette.card,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted
                )
            }
        }
    }
}
