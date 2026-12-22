package com.solo4.calendarreminder.calendar.di.modules.daydetails

import com.solo4.calendarreminder.calendar.data.repository.calendar.CalendarRepository
import com.solo4.calendarreminder.calendar.data.repository.daydetails.DayDetailsRepository
import com.solo4.calendarreminder.calendar.data.repository.notes.NotesRepository
import com.solo4.calendarreminder.calendar.presentation.daydetails.DayDetailsComponent
import com.solo4.calendarreminder.calendar.presentation.daydetails.content.DayDetailsViewModel
import com.solo4.calendarreminder.calendar.presentation.daydetails.content.model.DayIdParam
import com.solo4.calendarreminder.data.mapper.CalendarEventMapper
import org.koin.dsl.module

val dayDetailsModule = module {
    scope<DayDetailsComponent> {
        // data
        scoped { CalendarEventMapper() }
        scoped { CalendarRepository(get(), get(), get()) }
        scoped { DayDetailsRepository(get(), get()) }
        scoped { NotesRepository(get()) }

        // domain

        // presentation
        scoped { params ->
            DayDetailsViewModel(
                calendarRepository = get(),
                dayDetailsRepository = get(),
                notesRepository = get(),
                eventsNotificationManager = get(),
                calendar = get(),
                dayId = params.get<DayIdParam>().dayId,
            )
        }
    }
}