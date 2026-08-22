package com.solo4.calendarreminder.calendar.di.modules.notes

import com.solo4.calendarreminder.calendar.data.repository.notes.NotesRepository
import com.solo4.calendarreminder.calendar.presentation.notes.NotesComponent
import com.solo4.calendarreminder.calendar.presentation.notes.content.NotesViewModel
import com.solo4.calendarreminder.calendar.presentation.notes.content.mapper.NotesHistoryMapper
import org.koin.dsl.module

val notesModule = module {
    scope<NotesComponent> {
        scoped { NotesRepository(get()) }
        scoped { NotesHistoryMapper(get()) }
        scoped { NotesViewModel(get(), get(), get()) }
    }
}
