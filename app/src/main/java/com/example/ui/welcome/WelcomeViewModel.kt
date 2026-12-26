package com.example.ui.welcome

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.BookSidecarRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface WelcomeNavigationEvent {
    data object EnteredLibraryGrid : WelcomeNavigationEvent
    data class OpenSpecificBook(val uriString: String) : WelcomeNavigationEvent
    data object EnteredEmptyWorkspace : WelcomeNavigationEvent
}

class WelcomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = BookSidecarRepository.getInstance(application)

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _errorMessages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val errorMessages: SharedFlow<String> = _errorMessages.asSharedFlow()

    private val _navigationEvents = MutableSharedFlow<WelcomeNavigationEvent>(extraBufferCapacity = 1)
    val navigationEvents: SharedFlow<WelcomeNavigationEvent> = _navigationEvents.asSharedFlow()

    fun onFolderSelected(treeUri: Uri) {
        if (_isBusy.value) return
        _isBusy.value = true
        viewModelScope.launch {
            repository.completeWelcomeWithFolder(treeUri)
                .onSuccess {
                    _navigationEvents.tryEmit(WelcomeNavigationEvent.EnteredLibraryGrid)
                }
                .onFailure { error ->
                    _errorMessages.tryEmit(
                        error.localizedMessage ?: "Unable to read the selected folder."
                    )
                }
            _isBusy.value = false
        }
    }

    fun onBookSelected(pdfUri: Uri) {
        if (_isBusy.value) return
        _isBusy.value = true
        viewModelScope.launch {
            repository.completeWelcomeWithBook(pdfUri)
                .onSuccess { book ->
                    _navigationEvents.tryEmit(WelcomeNavigationEvent.OpenSpecificBook(book.uriString))
                }
                .onFailure { error ->
                    _errorMessages.tryEmit(
                        error.localizedMessage ?: "Could not open the selected PDF."
                    )
                }
            _isBusy.value = false
        }
    }

    fun onEmptyWorkspaceSelected() {
        if (_isBusy.value) return
        _isBusy.value = true
        viewModelScope.launch {
            repository.completeWelcomeEmptyWorkspace()
            _isBusy.value = false
            _navigationEvents.tryEmit(WelcomeNavigationEvent.EnteredEmptyWorkspace)
        }
    }
}
