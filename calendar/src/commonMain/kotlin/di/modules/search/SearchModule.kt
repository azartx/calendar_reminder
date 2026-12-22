package com.solo4.calendarreminder.calendar.di.modules.search

import com.solo4.calendarreminder.calendar.data.repository.search.SearchRepository
import com.solo4.calendarreminder.calendar.presentation.search.SearchComponent
import com.solo4.calendarreminder.calendar.presentation.search.content.SearchViewModel
import org.koin.dsl.module

val searchModule = module {
    scope<SearchComponent> {
        scoped { SearchRepository(get(), get(), get()) }
        scoped { SearchViewModel(get()) }
    }
}
