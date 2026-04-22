package com.ucepro.crewbudget.core.domain.models

sealed class ArchiveEvent {
    object ShowError : ArchiveEvent()
}