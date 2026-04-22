package com.ucepro.crewbudget.core.domain.`interface`

import com.ucepro.crewbudget.core.domain.models.Note
import kotlinx.coroutines.flow.Flow

interface NoteRepository {

    fun getNotes(): Flow<List<Note>>  // возвращает Flow

   suspend fun addNote(title: String)

    suspend fun deleteNote(id: Int)

    suspend fun upDateNote(note: Note)
}