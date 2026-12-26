package com.example.ui.shelf

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.local.BookWithCounts
import com.example.data.preferences.WorkspaceMode
import com.example.data.repository.BookSidecarRepository
import com.example.ui.theme.ReaderThemeMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ShelfUiState {
    data object Loading : ShelfUiState
    data class Ready(
        val books: List<BookWithCounts>,
        val themeMode: ReaderThemeMode,
        val libraryFolderUri: String?,
        val workspaceMode: WorkspaceMode?,
        val isScanningFolder: Boolean
    ) : ShelfUiState
}

class ShelfViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application
    private val repository = BookSidecarRepository.getInstance(application)

    private val _isScanningFolder = MutableStateFlow(false)
    private val _pendingRemoveBook = MutableStateFlow<BookWithCounts?>(null)
    val pendingRemoveBook: StateFlow<BookWithCounts?> = _pendingRemoveBook.asStateFlow()

    private val _openBookEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val openBookEvents: SharedFlow<String> = _openBookEvents.asSharedFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val errorMessages: SharedFlow<String> = _messages.asSharedFlow()

    val uiState: StateFlow<ShelfUiState> = combine(
        repository.observeShelfBooks(),
        repository.themeMode,
        repository.libraryFolderUri,
        repository.workspaceMode,
        _isScanningFolder
    ) { books, themeMode, folderUri, mode, scanning ->
        ShelfUiState.Ready(
            books = books,
            themeMode = themeMode,
            libraryFolderUri = folderUri,
            workspaceMode = mode,
            isScanningFolder = scanning
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ShelfUiState.Loading
    )

    init {
        viewModelScope.launch {
            repository.seedSampleBookIfFirstLaunch()
            val mode = repository.workspaceMode.first()
            val folder = repository.libraryFolderUri.first()
            if (mode == WorkspaceMode.LIBRARY_FOLDER && !folder.isNullOrBlank()) {
                _isScanningFolder.value = true
                repository.scanLibraryFolder(Uri.parse(folder))
                _isScanningFolder.value = false
            }
        }
    }

    fun onPdfPicked(uri: Uri) {
        viewModelScope.launch {
            repository.registerPickedPdf(uri)
                .onSuccess { book ->
                    _openBookEvents.tryEmit(book.uriString)
                }
                .onFailure { error ->
                    _messages.tryEmit(
                        error.localizedMessage ?: "Could not open the selected PDF."
                    )
                }
        }
    }

    fun rescanLibraryFolder() {
        val current = (uiState.value as? ShelfUiState.Ready)?.libraryFolderUri ?: return
        if (_isScanningFolder.value) return
        viewModelScope.launch {
            _isScanningFolder.value = true
            repository.scanLibraryFolder(Uri.parse(current))
                .onSuccess { count ->
                    val msg = when (count) {
                        0 -> app.getString(R.string.folder_scan_empty)
                        1 -> app.getString(R.string.folder_scan_complete_one)
                        else -> app.getString(R.string.folder_scan_complete_many, count)
                    }
                    _messages.tryEmit(msg)
                }
                .onFailure { error ->
                    _messages.tryEmit(
                        error.localizedMessage ?: "Unable to scan the library folder."
                    )
                }
            _isScanningFolder.value = false
        }
    }

    fun toggleThemeMode() {
        viewModelScope.launch {
            repository.toggleThemeMode()
        }
    }

    fun requestRemoveBook(book: BookWithCounts) {
        _pendingRemoveBook.value = book
    }

    fun dismissRemoveDialog() {
        _pendingRemoveBook.value = null
    }

    fun confirmRemoveBook() {
        val target = _pendingRemoveBook.value ?: return
        _pendingRemoveBook.value = null
        viewModelScope.launch {
            repository.removeBookSidecar(target.book.uriString)
        }
    }
}
