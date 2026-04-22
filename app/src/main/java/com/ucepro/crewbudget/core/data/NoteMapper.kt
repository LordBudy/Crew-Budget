package com.ucepro.crewbudget.core.data

import com.ucepro.crewbudget.core.data.db.model.NoteEntity
import com.ucepro.crewbudget.core.domain.models.Note

fun NoteEntity.toDomain() = Note(
    id = id,
    title = title,
    isCompleted = isCompleted
)

fun Note.toEntity() = NoteEntity(
    id = id,
    title = title,
    isCompleted = isCompleted
)