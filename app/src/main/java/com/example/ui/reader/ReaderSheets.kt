package com.example.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.RotateLeft
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.outlined.BorderColor
import androidx.compose.material.icons.outlined.ChangeHistory
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FlipToBack
import androidx.compose.material.icons.outlined.FlipToFront
import androidx.compose.material.icons.outlined.HorizontalRule
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.BlankPageEntity
import com.example.data.local.HighlightEntity
import com.example.data.local.MaskEntity
import com.example.data.local.PageNoteEntity
import com.example.data.local.PenStrokeEntity
import com.example.data.local.ShapeEntity
import com.example.data.local.SnippedImageEntity
import com.example.data.local.TextNoteEntity
import com.example.data.local.WaveformEntity
import com.example.data.local.resolvedSeries
import com.example.data.pdf.PdfChapterItem
import com.example.data.pdf.mapSourcePageToVisualPage
import com.example.ui.theme.HighlightColor
import com.example.ui.theme.LocalBookReaderColors
import com.example.ui.theme.MaskOpaqueDarkGrey
import com.example.ui.theme.PenColor
import com.example.ui.theme.ShapeType
import kotlin.math.roundToInt

private val DashedLineIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "DashedLine",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(2f, 11f)
            horizontalLineTo(7.5f)
            verticalLineTo(13f)
            horizontalLineTo(2f)
            close()

            moveTo(9.25f, 11f)
            horizontalLineTo(14.75f)
            verticalLineTo(13f)
            horizontalLineTo(9.25f)
            close()

            moveTo(16.5f, 11f)
            horizontalLineTo(22f)
            verticalLineTo(13f)
            horizontalLineTo(16.5f)
            close()
        }
    }.build()
}

fun ShapeType.icon(): ImageVector = when (this) {
    ShapeType.RECTANGLE -> Icons.Outlined.CropSquare
    ShapeType.CIRCLE -> Icons.Outlined.Circle
    ShapeType.ARROW -> Icons.Outlined.NorthEast
    ShapeType.LINE -> Icons.Outlined.HorizontalRule
    ShapeType.DASHED_LINE -> DashedLineIcon
    ShapeType.TRIANGLE -> Icons.Outlined.ChangeHistory
}

@Composable
fun HighlightActionBar(
    highlight: HighlightEntity,
    onRecolor: (HighlightColor) -> Unit,
    onEditNote: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalBookReaderColors.current
    val activeColor = HighlightColor.fromKey(highlight.colorKey)

    Surface(
        color = palette.hudScrim,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 6.dp,
        modifier = modifier
            .widthIn(max = 520.dp)
            .border(1.dp, palette.hairline, RoundedCornerShape(24.dp))
            .testTag("highlight_action_bar")
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            HighlightColor.entries.forEach { swatch ->
                val selected = swatch == activeColor
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable { onRecolor(swatch) }
                        .testTag("recolor_${swatch.key}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(swatch.swatch)
                            .then(
                                if (selected) {
                                    Modifier.border(2.dp, palette.inkPrimary, CircleShape)
                                } else {
                                    Modifier
                                }
                            )
                    )
                }
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(24.dp)
                    .background(palette.hairline)
            )

            IconButton(
                onClick = onEditNote,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("highlight_attach_note")
            ) {
                Icon(
                    imageVector = Icons.Outlined.EditNote,
                    contentDescription = stringResource(R.string.highlight_add_note),
                    tint = palette.inkPrimary
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("highlight_delete_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.highlight_delete),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
fun MaskActionBar(
    mask: MaskEntity,
    onToggleOpacity: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalBookReaderColors.current
    val toggleLabel = stringResource(
        if (mask.isRevealed) R.string.mask_hide else R.string.mask_reveal
    )
    val toggleIcon = if (mask.isRevealed) {
        Icons.Outlined.VisibilityOff
    } else {
        Icons.Outlined.Visibility
    }

    Surface(
        color = palette.hudScrim,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 6.dp,
        modifier = modifier
            .widthIn(max = 420.dp)
            .border(1.dp, palette.hairline, RoundedCornerShape(24.dp))
            .testTag("mask_action_bar")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = palette.card,
                contentColor = palette.inkPrimary,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onToggleOpacity)
                    .testTag("mask_toggle_opacity_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = toggleIcon,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = toggleLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(24.dp)
                    .background(palette.hairline)
            )

            Surface(
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                contentColor = MaterialTheme.colorScheme.error,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onDelete)
                    .testTag("mask_delete_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.mask_delete),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.action_delete),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun ShapeActionBar(
    shape: ShapeEntity,
    onChangeType: (ShapeType) -> Unit,
    onRecolor: (PenColor) -> Unit,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onResetRotation: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalBookReaderColors.current
    val activeType = ShapeType.fromKey(shape.shapeType)
    val activeColor = PenColor.fromKey(shape.colorKey)
    val angleRounded = shape.rotationDegrees.roundToInt() % 360

    Surface(
        color = palette.hudScrim,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 6.dp,
        modifier = modifier
            .widthIn(max = 520.dp)
            .border(1.dp, palette.hairline, RoundedCornerShape(20.dp))
            .testTag("shape_action_bar")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ShapeType.entries.forEach { type ->
                    val selected = type == activeType
                    Surface(
                        color = if (selected) palette.accent else palette.card,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else palette.inkPrimary,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onChangeType(type) }
                            .testTag("shape_bar_type_${type.key}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = type.icon(),
                                contentDescription = type.label,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(2.dp))
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(22.dp)
                        .background(palette.hairline)
                )

                IconButton(
                    onClick = onRotateLeft,
                    modifier = Modifier
                        .size(40.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("shape_rotate_left_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.RotateLeft,
                        contentDescription = stringResource(R.string.shape_rotate_left),
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Surface(
                    color = palette.card,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .border(1.dp, palette.hairline, RoundedCornerShape(10.dp))
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = angleRounded != 0, onClick = onResetRotation)
                        .testTag("shape_rotate_reset_button")
                ) {
                    Text(
                        text = stringResource(R.string.shape_angle_format, angleRounded),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (angleRounded != 0) palette.accent else palette.inkMuted,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }

                IconButton(
                    onClick = onRotateRight,
                    modifier = Modifier
                        .size(40.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("shape_rotate_right_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.RotateRight,
                        contentDescription = stringResource(R.string.shape_rotate_right),
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(22.dp)
                        .background(palette.hairline)
                )

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(40.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("shape_delete_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.shape_delete),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PenColor.entries.forEach { swatch ->
                    val selected = swatch == activeColor
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable { onRecolor(swatch) }
                            .testTag("shape_recolor_${swatch.key}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(swatch.color)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) palette.accent else palette.hairline,
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SnippetActionBar(
    snippet: SnippedImageEntity,
    onToggleAspectLock: () -> Unit,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onResetRotation: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalBookReaderColors.current
    val angleRounded = snippet.rotationDegrees.roundToInt() % 360

    Surface(
        color = palette.hudScrim,
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 6.dp,
        modifier = modifier
            .widthIn(max = 520.dp)
            .border(1.dp, palette.hairline, RoundedCornerShape(22.dp))
            .testTag("snippet_action_bar")
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Aspect-ratio lock toggle
            Surface(
                color = if (snippet.aspectLocked) palette.accent.copy(alpha = 0.16f) else palette.card,
                contentColor = if (snippet.aspectLocked) palette.accent else palette.inkMuted,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleAspectLock)
                    .testTag("snippet_aspect_lock_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (snippet.aspectLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                        contentDescription = stringResource(
                            if (snippet.aspectLocked) R.string.snip_aspect_lock else R.string.snip_aspect_unlock
                        ),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(
                            if (snippet.aspectLocked) R.string.snip_aspect_lock else R.string.snip_aspect_unlock
                        ),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(22.dp)
                    .background(palette.hairline)
            )

            // Rotate controls
            IconButton(
                onClick = onRotateLeft,
                modifier = Modifier
                    .size(40.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("snippet_rotate_left_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.RotateLeft,
                    contentDescription = stringResource(R.string.snip_rotate_left),
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Surface(
                color = palette.card,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .border(1.dp, palette.hairline, RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = angleRounded != 0, onClick = onResetRotation)
                    .testTag("snippet_rotate_reset_button")
            ) {
                Text(
                    text = stringResource(R.string.shape_angle_format, angleRounded),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (angleRounded != 0) palette.accent else palette.inkMuted,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }

            IconButton(
                onClick = onRotateRight,
                modifier = Modifier
                    .size(40.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("snippet_rotate_right_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.RotateRight,
                    contentDescription = stringResource(R.string.snip_rotate_right),
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(22.dp)
                    .background(palette.hairline)
            )

            // Duplicate pasted snippet
            IconButton(
                onClick = onDuplicate,
                modifier = Modifier
                    .size(40.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("snippet_duplicate_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = stringResource(R.string.snip_duplicate),
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Delete pasted snippet (and grouped annotations)
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(40.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("snippet_delete_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.snip_delete),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
fun WaveformActionBar(
    waveform: WaveformEntity,
    onCustomize: () -> Unit,
    onBringToFront: () -> Unit,
    onSendToBack: () -> Unit,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onResetRotation: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalBookReaderColors.current
    val angleRounded = waveform.rotationDegrees.roundToInt() % 360

    Surface(
        color = palette.hudScrim,
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 6.dp,
        modifier = modifier
            .widthIn(max = 540.dp)
            .border(1.dp, palette.hairline, RoundedCornerShape(22.dp))
            .testTag("waveform_action_bar")
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Live Customize toggle (opens Waves controls panel)
            Surface(
                color = palette.accent.copy(alpha = 0.16f),
                contentColor = palette.accent,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onCustomize)
                    .testTag("waveform_customize_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = stringResource(R.string.waveform_customize),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.waveform_customize),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(22.dp)
                    .background(palette.hairline)
            )

            // Layering: Bring to Front / Send to Back
            IconButton(
                onClick = onBringToFront,
                modifier = Modifier
                    .size(40.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("waveform_bring_front_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.FlipToFront,
                    contentDescription = stringResource(R.string.waveform_bring_front),
                    tint = if (waveform.zOrder >= 0) palette.accent else palette.inkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = onSendToBack,
                modifier = Modifier
                    .size(40.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("waveform_send_back_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.FlipToBack,
                    contentDescription = stringResource(R.string.waveform_send_back),
                    tint = if (waveform.zOrder < 0) palette.accent else palette.inkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(22.dp)
                    .background(palette.hairline)
            )

            // Rotate controls
            IconButton(
                onClick = onRotateLeft,
                modifier = Modifier
                    .size(40.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("waveform_rotate_left_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.RotateLeft,
                    contentDescription = stringResource(R.string.waveform_rotate_left),
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Surface(
                color = palette.card,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .border(1.dp, palette.hairline, RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = angleRounded != 0, onClick = onResetRotation)
                    .testTag("waveform_rotate_reset_button")
            ) {
                Text(
                    text = stringResource(R.string.shape_angle_format, angleRounded),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (angleRounded != 0) palette.accent else palette.inkMuted,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }

            IconButton(
                onClick = onRotateRight,
                modifier = Modifier
                    .size(40.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("waveform_rotate_right_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.RotateRight,
                    contentDescription = stringResource(R.string.waveform_rotate_right),
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(22.dp)
                    .background(palette.hairline)
            )

            IconButton(
                onClick = onDuplicate,
                modifier = Modifier
                    .size(40.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("waveform_duplicate_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = stringResource(R.string.waveform_duplicate),
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(40.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("waveform_delete_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.waveform_delete),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorSheet(
    target: NoteEditorTarget,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalBookReaderColors.current
    val initialText = remember(target) {
        when (target) {
            is NoteEditorTarget.NewPin -> ""
            is NoteEditorTarget.ExistingPin -> target.note.text
            is NoteEditorTarget.HighlightNote -> target.highlight.note
        }
    }
    var noteText by remember(target) { mutableStateOf(initialText) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val titleText = when (target) {
        is NoteEditorTarget.NewPin -> stringResource(R.string.note_editor_title_new)
        is NoteEditorTarget.ExistingPin -> stringResource(R.string.note_editor_title_edit)
        is NoteEditorTarget.HighlightNote -> stringResource(R.string.note_editor_title_highlight)
    }
    val pageLabel = when (target) {
        is NoteEditorTarget.NewPin -> "Page ${target.pageIndex + 1}"
        is NoteEditorTarget.ExistingPin -> "Page ${target.note.pageIndex + 1}"
        is NoteEditorTarget.HighlightNote -> "Page ${target.highlight.pageIndex + 1}"
    }
    val canDelete = target !is NoteEditorTarget.NewPin

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surfaceElevated,
        contentColor = palette.inkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.inkPrimary
                    )
                    Text(
                        text = pageLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkMuted
                    )
                }

                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_note_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.note_editor_hint),
                        color = palette.inkMuted
                    )
                },
                minLines = 4,
                maxLines = 8,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.hairline,
                    focusedTextColor = palette.inkPrimary,
                    unfocusedTextColor = palette.inkPrimary,
                    cursorColor = palette.accent,
                    focusedContainerColor = palette.canvas,
                    unfocusedContainerColor = palette.canvas
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_editor_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = palette.inkMuted
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onSave(noteText) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("save_note_button")
                ) {
                    Text(text = stringResource(R.string.action_save))
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextEditorSheet(
    target: TextEditorTarget,
    defaultColor: PenColor,
    defaultSize: TextSizePreset,
    onDismiss: () -> Unit,
    onSave: (text: String, color: PenColor, sizePreset: TextSizePreset) -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalBookReaderColors.current
    val initialText = remember(target) {
        when (target) {
            is TextEditorTarget.NewText -> ""
            is TextEditorTarget.ExistingText -> target.note.text
        }
    }
    val initialColor = remember(target, defaultColor) {
        when (target) {
            is TextEditorTarget.NewText -> defaultColor
            is TextEditorTarget.ExistingText -> PenColor.fromKey(target.note.colorKey)
        }
    }
    val initialSize = remember(target, defaultSize) {
        when (target) {
            is TextEditorTarget.NewText -> defaultSize
            is TextEditorTarget.ExistingText -> TextSizePreset.closest(target.note.fontSizeNorm)
        }
    }

    var textValue by remember(target) { mutableStateOf(initialText) }
    var chosenColor by remember(target) { mutableStateOf(initialColor) }
    var chosenSize by remember(target) { mutableStateOf(initialSize) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val titleText = when (target) {
        is TextEditorTarget.NewText -> stringResource(R.string.text_editor_title_new)
        is TextEditorTarget.ExistingText -> stringResource(R.string.text_editor_title_edit)
    }
    val pageLabel = when (target) {
        is TextEditorTarget.NewText -> "Page ${target.pageIndex + 1}"
        is TextEditorTarget.ExistingText -> "Page ${target.note.pageIndex + 1}"
    }
    val canDelete = target is TextEditorTarget.ExistingText

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surfaceElevated,
        contentColor = palette.inkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.inkPrimary
                    )
                    Text(
                        text = pageLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkMuted
                    )
                }

                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_text_note_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 10 ink color swatches
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PenColor.entries.forEach { swatch ->
                    val selected = swatch == chosenColor
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { chosenColor = swatch }
                            .testTag("text_editor_color_${swatch.key}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(swatch.color)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) palette.accent else palette.hairline,
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Text size selector
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextSizePreset.entries.forEach { preset ->
                    val selected = preset == chosenSize
                    Surface(
                        color = if (selected) palette.accent else palette.card,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else palette.inkPrimary,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { chosenSize = preset }
                            .testTag("text_editor_size_${preset.key}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = textValue,
                onValueChange = { textValue = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.text_editor_hint),
                        color = palette.inkMuted
                    )
                },
                minLines = 4,
                maxLines = 8,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.hairline,
                    focusedTextColor = palette.inkPrimary,
                    unfocusedTextColor = palette.inkPrimary,
                    cursorColor = palette.accent,
                    focusedContainerColor = palette.canvas,
                    unfocusedContainerColor = palette.canvas
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("text_editor_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = palette.inkMuted
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onSave(textValue, chosenColor, chosenSize) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("save_text_note_button")
                ) {
                    Text(text = stringResource(R.string.action_save))
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

private sealed interface AnnotationItem {
    val pageIndex: Int

    data class BlankPage(val entity: BlankPageEntity) : AnnotationItem {
        override val pageIndex: Int get() = entity.pageIndex
    }

    data class Highlight(val entity: HighlightEntity) : AnnotationItem {
        override val pageIndex: Int get() = entity.pageIndex
    }

    data class Mask(val entity: MaskEntity) : AnnotationItem {
        override val pageIndex: Int get() = entity.pageIndex
    }

    data class Shape(val entity: ShapeEntity) : AnnotationItem {
        override val pageIndex: Int get() = entity.pageIndex
    }

    data class StrokeGroup(override val pageIndex: Int, val count: Int) : AnnotationItem

    data class TextNote(val entity: TextNoteEntity) : AnnotationItem {
        override val pageIndex: Int get() = entity.pageIndex
    }

    data class Note(val entity: PageNoteEntity) : AnnotationItem {
        override val pageIndex: Int get() = entity.pageIndex
    }

    data class SnippedImage(val entity: SnippedImageEntity) : AnnotationItem {
        override val pageIndex: Int get() = entity.pageIndex
    }

    data class Waveform(val entity: WaveformEntity) : AnnotationItem {
        override val pageIndex: Int get() = entity.pageIndex
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnnotationsIndexSheet(
    highlights: List<HighlightEntity>,
    masks: List<MaskEntity> = emptyList(),
    shapes: List<ShapeEntity>,
    penStrokes: List<PenStrokeEntity>,
    textNotes: List<TextNoteEntity>,
    notes: List<PageNoteEntity>,
    blankPages: List<BlankPageEntity>,
    snippedImages: List<SnippedImageEntity> = emptyList(),
    waveforms: List<WaveformEntity> = emptyList(),
    onJumpToPage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalBookReaderColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val items = remember(highlights, masks, shapes, penStrokes, textNotes, notes, blankPages, snippedImages, waveforms) {
        val strokeGroups = penStrokes
            .groupBy { it.pageIndex }
            .map { (page, list) -> AnnotationItem.StrokeGroup(page, list.size) }
        (blankPages.map { AnnotationItem.BlankPage(it) } +
            snippedImages.map { AnnotationItem.SnippedImage(it) } +
            waveforms.map { AnnotationItem.Waveform(it) } +
            highlights.map { AnnotationItem.Highlight(it) } +
            masks.map { AnnotationItem.Mask(it) } +
            shapes.map { AnnotationItem.Shape(it) } +
            strokeGroups +
            textNotes.map { AnnotationItem.TextNote(it) } +
            notes.map { AnnotationItem.Note(it) }).sortedBy { it.pageIndex }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surfaceElevated,
        contentColor = palette.inkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.annotations_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.inkPrimary
                )
                Text(
                    text = "${highlights.size} hl • ${snippedImages.size} snip • ${waveforms.size} wave • ${shapes.size} sh",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.inkMuted
                )
            }

            HorizontalDivider(color = palette.hairline)

            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp, vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.annotations_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.inkMuted
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items) { item ->
                        when (item) {
                            is AnnotationItem.BlankPage -> {
                                Surface(
                                    color = palette.canvas,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, palette.hairline, RoundedCornerShape(12.dp))
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onJumpToPage(item.pageIndex) }
                                        .testTag("annotation_blank_page_${item.entity.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.NoteAdd,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = "Added blank page",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.inkPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "p. ${item.pageIndex + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.accent
                                        )
                                    }
                                }
                            }

                            is AnnotationItem.Highlight -> {
                                val hColor = HighlightColor.fromKey(item.entity.colorKey)
                                Surface(
                                    color = palette.canvas,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, palette.hairline, RoundedCornerShape(12.dp))
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onJumpToPage(item.pageIndex) }
                                        .testTag("annotation_highlight_${item.entity.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(hColor.swatch)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Outlined.BorderColor,
                                                    contentDescription = null,
                                                    tint = palette.inkMuted,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "${hColor.label} highlight",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = palette.inkPrimary
                                                )
                                            }
                                            if (item.entity.note.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = item.entity.note,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = palette.inkMuted,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "p. ${item.pageIndex + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.accent
                                        )
                                    }
                                }
                            }

                            is AnnotationItem.Mask -> {
                                Surface(
                                    color = palette.canvas,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, palette.hairline, RoundedCornerShape(12.dp))
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onJumpToPage(item.pageIndex) }
                                        .testTag("annotation_mask_${item.entity.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(
                                                    if (item.entity.isRevealed) {
                                                        MaskOpaqueDarkGrey.copy(alpha = 0f)
                                                    } else {
                                                        MaskOpaqueDarkGrey
                                                    }
                                                )
                                                .border(
                                                    1.dp,
                                                    MaskOpaqueDarkGrey,
                                                    RoundedCornerShape(3.dp)
                                                )
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = if (item.entity.isRevealed) {
                                                "Mask box (revealed • 0% opacity)"
                                            } else {
                                                "Mask box (covered • dark grey)"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.inkPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "p. ${item.pageIndex + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.accent
                                        )
                                    }
                                }
                            }

                            is AnnotationItem.Shape -> {
                                val sType = ShapeType.fromKey(item.entity.shapeType)
                                val sColor = PenColor.fromKey(item.entity.colorKey)
                                Surface(
                                    color = palette.canvas,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, palette.hairline, RoundedCornerShape(12.dp))
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onJumpToPage(item.pageIndex) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = sType.icon(),
                                            contentDescription = null,
                                            tint = sColor.color,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = "${sColor.label} ${sType.label.lowercase()}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.inkPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "p. ${item.pageIndex + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.accent
                                        )
                                    }
                                }
                            }

                            is AnnotationItem.Waveform -> {
                                val series = item.entity.resolvedSeries()
                                val wfType = WaveformType.fromKey(item.entity.waveformType)
                                val wfColor = PenColor.fromKey(item.entity.colorKey)
                                val titleText = if (series.size > 1) {
                                    "${series.size} Waves on Axis"
                                } else {
                                    wfType.label
                                }
                                val subtitleText = if (series.size > 1) {
                                    series.joinToString(" • ") { s ->
                                        val label = WaveformType.fromKey(s.waveformType).shortLabel
                                        if (s.isVisible) "$label ${s.phaseDegrees.roundToInt()}°" else "$label (hidden)"
                                    }
                                } else {
                                    "${formatWaveformNumber(item.entity.cycles, 1)} cyc • ${(item.entity.amplitude * 100f).roundToInt()}% amp • ${item.entity.phaseDegrees.roundToInt()}°"
                                }
                                Surface(
                                    color = palette.canvas,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, palette.hairline, RoundedCornerShape(12.dp))
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onJumpToPage(item.pageIndex) }
                                        .testTag("annotation_waveform_${item.entity.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Waves,
                                            contentDescription = null,
                                            tint = wfColor.color,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = titleText,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = palette.inkPrimary
                                            )
                                            Text(
                                                text = subtitleText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.inkMuted,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "p. ${item.pageIndex + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.accent
                                        )
                                    }
                                }
                            }

                            is AnnotationItem.StrokeGroup -> {
                                Surface(
                                    color = palette.canvas,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, palette.hairline, RoundedCornerShape(12.dp))
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onJumpToPage(item.pageIndex) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Draw,
                                            contentDescription = null,
                                            tint = palette.inkMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        val noun = if (item.count == 1) "pen stroke" else "pen strokes"
                                        Text(
                                            text = "${item.count} $noun",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.inkPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "p. ${item.pageIndex + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.accent
                                        )
                                    }
                                }
                            }

                            is AnnotationItem.TextNote -> {
                                val tColor = PenColor.fromKey(item.entity.colorKey)
                                Surface(
                                    color = palette.canvas,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, palette.hairline, RoundedCornerShape(12.dp))
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onJumpToPage(item.pageIndex) }
                                        .testTag("annotation_text_note_${item.entity.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.TextFields,
                                            contentDescription = null,
                                            tint = tColor.color,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = item.entity.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.inkPrimary,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "p. ${item.pageIndex + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.accent
                                        )
                                    }
                                }
                            }

                            is AnnotationItem.Note -> {
                                Surface(
                                    color = palette.canvas,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, palette.hairline, RoundedCornerShape(12.dp))
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onJumpToPage(item.pageIndex) }
                                        .testTag("annotation_note_${item.entity.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.StickyNote2,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = item.entity.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.inkPrimary,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "p. ${item.pageIndex + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.accent
                                        )
                                    }
                                }
                            }

                            is AnnotationItem.SnippedImage -> {
                                Surface(
                                    color = palette.canvas,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, palette.hairline, RoundedCornerShape(12.dp))
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onJumpToPage(item.pageIndex) }
                                        .testTag("annotation_snippet_${item.entity.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCut,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = "Pasted image snippet",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.inkPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "p. ${item.pageIndex + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.accent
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

private data class VisibleChapterRow(
    val item: PdfChapterItem,
    val depth: Int,
    val visualPage: Int,
    val hasChildren: Boolean,
    val isExpanded: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChaptersSheet(
    chapters: List<PdfChapterItem>,
    blankPages: List<BlankPageEntity>,
    currentPage: Int,
    isLoading: Boolean,
    onSelectChapter: (sourcePageIndex: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalBookReaderColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }

    // Default all chapters with children to expanded so subchapters are immediately visible & clickable
    val expandedState = remember(chapters) {
        mutableStateMapOf<String, Boolean>().apply {
            fun initExpanded(nodes: List<PdfChapterItem>) {
                nodes.forEach { node ->
                    if (node.children.isNotEmpty()) {
                        this[node.id] = true
                        initExpanded(node.children)
                    }
                }
            }
            initExpanded(chapters)
        }
    }

    val filteredChapters = remember(chapters, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            chapters
        } else {
            fun filterNode(node: PdfChapterItem): PdfChapterItem? {
                val matchedChildren = node.children.mapNotNull(::filterNode)
                val selfMatches = node.title.contains(q, ignoreCase = true)
                return when {
                    selfMatches -> node
                    matchedChildren.isNotEmpty() -> node.copy(children = matchedChildren)
                    else -> null
                }
            }
            chapters.mapNotNull(::filterNode)
        }
    }

    val visibleRows = remember(filteredChapters, expandedState.toMap(), blankPages, searchQuery) {
        val rows = mutableListOf<VisibleChapterRow>()
        val forceExpand = searchQuery.isNotBlank()
        fun append(nodes: List<PdfChapterItem>, depth: Int) {
            nodes.forEach { node ->
                val hasKids = node.children.isNotEmpty()
                val isExp = if (forceExpand) true else (expandedState[node.id] ?: true)
                val visualPage = mapSourcePageToVisualPage(node.sourcePageIndex, blankPages)
                rows.add(
                    VisibleChapterRow(
                        item = node,
                        depth = depth,
                        visualPage = visualPage,
                        hasChildren = hasKids,
                        isExpanded = isExp
                    )
                )
                if (hasKids && isExp) {
                    append(node.children, depth + 1)
                }
            }
        }
        append(filteredChapters, 0)
        rows.toList()
    }

    val activeItemId = remember(visibleRows, currentPage) {
        visibleRows.lastOrNull { it.visualPage <= currentPage }?.item?.id
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surfaceElevated,
        contentColor = palette.inkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MenuBook,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = stringResource(R.string.chapters_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.inkPrimary
                    )
                }
                if (chapters.isNotEmpty()) {
                    val totalSubchapters = remember(chapters) {
                        fun countSubs(list: List<PdfChapterItem>): Int =
                            list.sumOf { it.children.size + countSubs(it.children) }
                        countSubs(chapters)
                    }
                    Text(
                        text = if (totalSubchapters > 0) {
                            "${chapters.size} ch • $totalSubchapters sub"
                        } else {
                            "${chapters.size} sections"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkMuted
                    )
                }
            }

            if (chapters.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.chapters_search_hint),
                            color = palette.inkMuted
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = palette.inkMuted
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.action_cancel),
                                    tint = palette.inkMuted
                                )
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.hairline,
                        focusedTextColor = palette.inkPrimary,
                        unfocusedTextColor = palette.inkPrimary,
                        cursorColor = palette.accent,
                        focusedContainerColor = palette.canvas,
                        unfocusedContainerColor = palette.canvas
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("chapters_search_input")
                )
            }

            HorizontalDivider(color = palette.hairline)

            when {
                isLoading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp, vertical = 44.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = palette.accent,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = stringResource(R.string.chapters_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkMuted
                        )
                    }
                }

                visibleRows.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp, vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.chapters_empty),
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.inkMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chapters_list"),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(visibleRows, key = { it.item.id }) { row ->
                            val isActive = row.item.id == activeItemId
                            val isTopChapter = row.depth == 0
                            val indentDp = (row.depth.coerceAtMost(3) * 18).dp

                            Surface(
                                color = when {
                                    isActive -> palette.accent.copy(alpha = 0.12f)
                                    isTopChapter -> palette.canvas
                                    else -> palette.canvas.copy(alpha = 0.65f)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = indentDp)
                                    .border(
                                        width = if (isActive) 1.5.dp else 1.dp,
                                        color = if (isActive) palette.accent else palette.hairline,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectChapter(row.item.sourcePageIndex) }
                                    .testTag("chapter_item_${row.item.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = if (row.hasChildren) 4.dp else 14.dp,
                                            end = 14.dp,
                                            top = if (isTopChapter) 10.dp else 8.dp,
                                            bottom = if (isTopChapter) 10.dp else 8.dp
                                        ),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (row.hasChildren && searchQuery.isBlank()) {
                                        IconButton(
                                            onClick = {
                                                expandedState[row.item.id] = !(expandedState[row.item.id] ?: true)
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("chapter_toggle_${row.item.id}")
                                        ) {
                                            Icon(
                                                imageVector = if (row.isExpanded) {
                                                    Icons.Outlined.ExpandMore
                                                } else {
                                                    Icons.Outlined.ChevronRight
                                                },
                                                contentDescription = null,
                                                tint = palette.inkMuted
                                            )
                                        }
                                    } else if (!isTopChapter) {
                                        Box(
                                            modifier = Modifier
                                                .padding(end = 10.dp)
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (isActive) palette.accent else palette.inkMuted.copy(alpha = 0.6f))
                                        )
                                    }

                                    Text(
                                        text = row.item.title,
                                        style = if (isTopChapter) {
                                            MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold
                                            )
                                        } else {
                                            MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                        },
                                        color = if (isActive) palette.accent else palette.inkPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Text(
                                        text = "p. ${row.visualPage + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isActive) palette.accent else palette.inkMuted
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

