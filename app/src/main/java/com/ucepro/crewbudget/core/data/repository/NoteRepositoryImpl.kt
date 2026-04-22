package com.ucepro.crewbudget.core.data.repository

import com.ucepro.crewbudget.core.data.db.interfaces.NoteDao
import com.ucepro.crewbudget.core.data.db.model.NoteEntity
import com.ucepro.crewbudget.core.data.toDomain
import com.ucepro.crewbudget.core.data.toEntity
import com.ucepro.crewbudget.core.domain.`interface`.NoteRepository
import com.ucepro.crewbudget.core.domain.models.Note
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map


class NoteRepositoryImpl(private val  dao: NoteDao): NoteRepository{

    override fun getNotes(): Flow<List<Note>> {
        return dao.observeAll().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun addNote(title: String) {
        dao.addNote(NoteEntity(title = title))
    }

    override suspend fun deleteNote(id: Int) {
        dao.deleteNote(NoteEntity(id = id, title = ""))
    }

    override suspend fun upDateNote(note: Note) {
        dao.updateNote(note.toEntity())
    }
}