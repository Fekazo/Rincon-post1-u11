package com.lab.feature.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lab.feature.domain.model.Note
import com.lab.feature.domain.repository.NoteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class NotesUiState {
    object Loading : NotesUiState()
    data class Success(val notes: List<Note>) : NotesUiState()
    data class Error(val message: String) : NotesUiState()
}

sealed class NotesEvent {
    data class NavigateToDetail(val noteId: String) : NotesEvent()
    object NoteDeleted : NotesEvent()
}

@HiltViewModel
class NotesViewModel @Inject constructor(
    private val noteRepository: NoteRepository,
) : ViewModel() {

    private val _uiState =
        MutableStateFlow<NotesUiState>(NotesUiState.Loading)
    val uiState: StateFlow<NotesUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<NotesEvent>()
    val events: SharedFlow<NotesEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            noteRepository.getNotes()
                .catch { e -> _uiState.value = NotesUiState.Error(e.message
                    ?: "Error") }
                .collect { notes -> _uiState.value =
                    NotesUiState.Success(notes) }
        }
    }

    fun onNoteClicked(noteId: String) {
        viewModelScope.launch {
            _events.emit(NotesEvent.NavigateToDetail(noteId))
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            noteRepository.deleteNote(noteId)
            _events.emit(NotesEvent.NoteDeleted)
        }
    }
}
