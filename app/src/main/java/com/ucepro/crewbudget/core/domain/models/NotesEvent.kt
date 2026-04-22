package com.ucepro.crewbudget.core.domain.models

sealed class NotesEvent {
    object NavigateToArchive : NotesEvent()
    object ShowError : NotesEvent()
}