package com.example.ui.common

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.result.contract.ActivityResultContracts

/**
 * Same as [ActivityResultContracts.OpenDocument], but the intent also carries
 * FLAG_GRANT_PERSISTABLE_URI_PERMISSION. Without that flag the system only gives a temporary
 * grant, so takePersistableUriPermission() fails and the PDF becomes unreadable after the
 * process restarts ("Permission Denial ... requires that you obtain access using
 * ACTION_OPEN_DOCUMENT").
 *
 * Optionally opens the picker at [initialUri] (useful when relocating a missing PDF).
 */
class OpenPersistablePdf(private val initialUri: String? = null) :
    ActivityResultContracts.OpenDocument() {

    override fun createIntent(context: Context, input: Array<String>): Intent {
        return super.createIntent(context, input).apply {
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            )
            if (!initialUri.isNullOrBlank() && android.os.Build.VERSION.SDK_INT >= 26) {
                runCatching {
                    val parsed = Uri.parse(initialUri)
                    if (DocumentsContract.isDocumentUri(context, parsed)) {
                        putExtra(DocumentsContract.EXTRA_INITIAL_URI, parsed)
                    }
                }
            }
        }
    }
}

/** Same idea for folder selection (library folder). */
class OpenPersistableTree : ActivityResultContracts.OpenDocumentTree() {
    override fun createIntent(context: Context, input: Uri?): Intent {
        return super.createIntent(context, input).apply {
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
            )
        }
    }
}
