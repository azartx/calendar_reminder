package com.solo4.calendarreminder.calendar.di.modules.notes

import com.solo4.calendarreminder.calendar.data.repository.notes.NotesRepository
import com.solo4.calendarreminder.calendar.presentation.notes.content.NotesViewModel
import com.solo4.calendarreminder.calendar.presentation.notes.content.mapper.NotesHistoryMapper
import com.solo4.calendarreminder.calendar.presentation.notes.details.NoteDetailsComponent
import com.solo4.calendarreminder.calendar.presentation.notes.details.NoteDetailsViewModel
import com.solo4.calendarreminder.calendar.presentation.notes.details.model.NoteHistoryIdParam
import com.solo4.calendarreminder.calendar.presentation.notes.list.NotesListComponent
import org.koin.dsl.module

val notesModule = module {
    scope<NotesListComponent> {
        scoped { NotesRepository(get()) }
        scoped { NotesHistoryMapper(get()) }
        scoped { NotesViewModel(get(), get(), get()) }
    }
    scope<NoteDetailsComponent> {
        scoped { NotesRepository(get()) }
        scoped { NotesHistoryMapper(get()) }
        scoped { params ->
            NoteDetailsViewModel(
                historyId = params.get<NoteHistoryIdParam>().historyId,
                notesRepository = get(),
                historyMapper = get(),
                calendar = get(),
            )
        }
    }
}
