package com.ucepro.crewbudget.core.presentation.screens.archive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ucepro.crewbudget.core.domain.`interface`.NoteRepository
import com.ucepro.crewbudget.core.domain.models.ArchiveEvent
import com.ucepro.crewbudget.core.domain.models.Note
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.map

data class ArchiveUiState(
    val notes: List<Note> = emptyList(),
    val isLoading: Boolean = false
)
class ArchiveViewModel(private val repository: NoteRepository): ViewModel() {
    private val _state = MutableStateFlow(ArchiveUiState())
    val state: StateFlow<ArchiveUiState> = _state.asStateFlow()
    private val _events = MutableSharedFlow<ArchiveEvent>()
    val events: SharedFlow<ArchiveEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.getNotes()
                .map { notes -> notes.filter { it.isCompleted } }
                .collect { notes ->
                    _state.update { it.copy(notes = notes) }
                }
        }
    }
    fun clearArchive() {
        viewModelScope.launch {
            try {
                state.value.notes.forEach { repository.deleteNote(it.id) }
            } catch (e: Exception) {
                _events.emit(ArchiveEvent.ShowError)
            }
        }
    }
    fun unarchiveNote(note: Note) {
        viewModelScope.launch {
            try {
                repository.upDateNote(note.copy(isCompleted = false))
            } catch (e: Exception) {
                _events.emit(ArchiveEvent.ShowError)
            }
        }
    }
}