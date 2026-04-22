package com.ucepro.crewbudget.core.presentation.screens.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ucepro.crewbudget.core.domain.`interface`.NoteRepository
import com.ucepro.crewbudget.core.domain.models.Note
import com.ucepro.crewbudget.core.domain.models.NotesEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch


data class MainUiState(
    // Архив
    val notes: List<Note> = emptyList(),  // ← список заметок
    val isLoading: Boolean = false        // флаг загрузки данных
)

class MainViewModel(private val repository: NoteRepository) : ViewModel() {

    private val _state = MutableStateFlow(MainUiState())
    val state: StateFlow<MainUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<NotesEvent>()
    val events: SharedFlow<NotesEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.getNotes()
                .map { notes -> notes.filter { !it.isCompleted } }
                .collect { notes ->
                _state.update { it.copy(notes = notes) }
            }
        }
    }
    fun addNote(text: String) {
        viewModelScope.launch {
            try {
                repository.addNote(text)
            } catch (e: Exception) {
                _events.emit(NotesEvent.ShowError)
            }
        }
    }
    fun updateNote(note: Note) {
        viewModelScope.launch {
            try {
                repository.upDateNote(note)
            } catch (e: Exception) {
                _events.emit(NotesEvent.ShowError)
            }
        }
    }
}