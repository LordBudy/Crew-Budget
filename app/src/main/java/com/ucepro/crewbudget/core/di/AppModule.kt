package com.ucepro.crewbudget.core.di

import androidx.room.Room
import com.ucepro.crewbudget.core.data.db.AppDatabase
import com.ucepro.crewbudget.core.data.repository.NoteRepositoryImpl
import com.ucepro.crewbudget.core.domain.`interface`.NoteRepository
import com.ucepro.crewbudget.core.presentation.screens.archive.ArchiveViewModel
import com.ucepro.crewbudget.core.presentation.screens.main.MainViewModel
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val appModule = module {

    // DB
    single {
        Room.databaseBuilder(
            get(),
            AppDatabase::class.java,
            "note_database"
        ).build()
    }
    single {
        get<AppDatabase>().noteDao() }

    // Repo
    single<NoteRepository> { NoteRepositoryImpl(get()) }

    // ViewModels
    viewModel { MainViewModel(get()) }

    viewModel { ArchiveViewModel(get()) }
}
