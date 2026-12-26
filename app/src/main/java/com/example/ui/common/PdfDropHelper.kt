package com.example.ui.common

import android.app.Activity
import android.content.ClipDescription
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.mimeTypes
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalBookReaderColors
import java.io.File
import java.io.FileInputStream

/**
 * Container supporting Android drag-and-drop (dragEnterEvent / dropEvent equivalent) for PDFs,
 * enabling Empty Workspace and Reader canvases to open dropped PDF files directly.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PdfDropTargetContainer(
    onPdfDropped: (Uri) -> Unit,
    onInvalidDrop: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val palette = LocalBookReaderColors.current
    var isDragHovering by remember { mutableStateOf(false) }

    val dropTarget = remember(context, activity, onPdfDropped, onInvalidDrop) {
        object : DragAndDropTarget {
            override fun onEntered(event: DragAndDropEvent) {
                isDragHovering = true
            }

            override fun onExited(event: DragAndDropEvent) {
                isDragHovering = false
            }

            override fun onEnded(event: DragAndDropEvent) {
                isDragHovering = false
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                isDragHovering = false
                val pdfUri = extractDroppedPdfUri(context, activity, event)
                return if (pdfUri != null) {
                    onPdfDropped(pdfUri)
                    true
                } else {
                    onInvalidDrop()
                    false
                }
            }
        }
    }

    Box(
        modifier = modifier.dragAndDropTarget(
            shouldStartDragAndDrop = { startEvent ->
                val mimes = startEvent.mimeTypes()
                mimes.isEmpty() || mimes.any { mime ->
                    mime.equals("application/pdf", ignoreCase = true) ||
                        mime.equals("application/octet-stream", ignoreCase = true) ||
                        mime.equals(ClipDescription.MIMETYPE_TEXT_URILIST, ignoreCase = true) ||
                        mime.startsWith("application/") ||
                        mime == "*/*"
                }
            },
            target = dropTarget
        )
    ) {
        content()

        AnimatedVisibility(
            visible = isDragHovering,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.canvas.copy(alpha = 0.86f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        color = palette.accent,
                        cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f))
                        )
                    )
                }

                Surface(
                    color = palette.surfaceElevated,
                    shape = RoundedCornerShape(20.dp),
                    shadowElevation = 6.dp,
                    modifier = Modifier.border(1.dp, palette.hairline, RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 32.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            color = palette.accent.copy(alpha = 0.14f),
                            shape = CircleShape,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.PictureAsPdf,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.drop_pdf_overlay_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.inkPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.drop_pdf_overlay_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

internal fun extractDroppedPdfUri(
    context: Context,
    activity: Activity?,
    event: DragAndDropEvent
): Uri? {
    val androidEvent = event.toAndroidDragEvent()
    val clipData = androidEvent.clipData ?: return null
    if (clipData.itemCount <= 0) return null

    runCatching { activity?.requestDragAndDropPermissions(androidEvent) }

    for (i in 0 until clipData.itemCount) {
        val item = clipData.getItemAt(i)
        val uri = item.uri ?: item.text?.toString()?.trim()?.let { raw ->
            if (raw.startsWith("content://") || raw.startsWith("file://")) Uri.parse(raw) else null
        }
        if (uri != null && isPdfUri(context, uri)) {
            return uri
        }
    }
    return null
}

internal fun isPdfUri(context: Context, uri: Uri): Boolean {
    val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
    if (mime.equals("application/pdf", ignoreCase = true)) return true

    val pathOrSeg = uri.lastPathSegment.orEmpty()
    if (pathOrSeg.endsWith(".pdf", ignoreCase = true)) return true

    val displayName = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull().orEmpty()
    if (displayName.endsWith(".pdf", ignoreCase = true)) return true

    return runCatching {
        val stream = if (uri.scheme == "file") {
            uri.path?.let { FileInputStream(File(it)) }
        } else {
            context.contentResolver.openInputStream(uri)
        }
        stream?.use { input ->
            val header = ByteArray(5)
            val read = input.read(header)
            read >= 4 && header[0] == '%'.code.toByte() &&
                header[1] == 'P'.code.toByte() &&
                header[2] == 'D'.code.toByte() &&
                header[3] == 'F'.code.toByte()
        } ?: false
    }.getOrDefault(false)
}
