package com.ucepro.crewbudget.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.ucepro.crewbudget.core.data.db.interfaces.NoteDao
import com.ucepro.crewbudget.core.data.db.model.NoteEntity


@Database(
    entities = [NoteEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun noteDao(): NoteDao

}
