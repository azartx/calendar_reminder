package com.solo4.calendarreminder.calendar.presentation.search.content

import com.solo4.calendarreminder.calendar.data.repository.search.SearchRepository
import com.solo4.calendarreminder.data.database.entity.EventEntity
import com.solo4.calendarreminder.data.database.entity.NotesHistoryEntity
import com.solo4.calendarreminder.data.mapper.CalendarEventMapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import testutil.InMemoryEventsDao
import testutil.InMemoryNotesDao
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    private lateinit var testDispatcher: TestDispatcher

    private fun runViewModelTest(block: suspend TestScope.() -> Unit) = runTest {
        testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            block()
        } finally {
            Dispatchers.resetMain()
        }
    }

    private suspend fun createFixture(): Pair<InMemoryEventsDao, InMemoryNotesDao> {
        val eventsDao = InMemoryEventsDao()
        val notesDao = InMemoryNotesDao()
        eventsDao.setEvent(
            EventEntity(
                id = 0,
                dayId = 20261222L,
                title = "Doctor visit",
                description = "Annual checkup",
                eventTimeMillis = 0L,
                scheduleBeforeMillis = -1L,
            )
        )
        eventsDao.setEvent(
            EventEntity(
                id = 0,
                dayId = 20261223L,
                title = "Shopping",
                description = "Buy milk",
                eventTimeMillis = 0L,
                scheduleBeforeMillis = -1L,
            )
        )
        notesDao.insertHistory(
            NotesHistoryEntity(
                title = "Doctor note",
                text = "Take pills",
                createdAtMillis = 10L,
            )
        )
        return eventsDao to notesDao
    }

    @Test
    fun searchIsDebouncedAndReturnsEventsAndNotes() = runViewModelTest {
        val (eventsDao, notesDao) = createFixture()
        val viewModel = SearchViewModel(
            SearchRepository(eventsDao, notesDao, CalendarEventMapper(), testDispatcher)
        )

        viewModel.onQueryChanged("doctor")

        assertTrue(viewModel.screenState.value.isSearching)
        advanceTimeBy(249)
        assertTrue(viewModel.screenState.value.events.isEmpty())
        assertTrue(viewModel.screenState.value.notes.isEmpty())

        advanceTimeBy(1)
        advanceUntilIdle()

        val state = viewModel.screenState.value
        assertFalse(state.isSearching)
        assertEquals(listOf("Doctor visit"), state.events.map { it.title })
        assertEquals(listOf("Doctor note"), state.notes.map { it.title })
    }

    @Test
    fun blankQueryClearsResultsAndCancelsPendingSearch() = runViewModelTest {
        val (eventsDao, notesDao) = createFixture()
        val viewModel = SearchViewModel(
            SearchRepository(eventsDao, notesDao, CalendarEventMapper(), testDispatcher)
        )

        viewModel.onQueryChanged("doctor")
        advanceTimeBy(100)
        viewModel.onQueryChanged("   ")
        advanceUntilIdle()

        val state = viewModel.screenState.value
        assertFalse(state.isSearching)
        assertTrue(state.events.isEmpty())
        assertTrue(state.notes.isEmpty())
    }

    @Test
    fun newQueryReplacesPendingSearchResults() = runViewModelTest {
        val (eventsDao, notesDao) = createFixture()
        val viewModel = SearchViewModel(
            SearchRepository(eventsDao, notesDao, CalendarEventMapper(), testDispatcher)
        )

        viewModel.onQueryChanged("doctor")
        advanceTimeBy(100)
        viewModel.onQueryChanged("shop")
        advanceUntilIdle()

        val state = viewModel.screenState.value
        assertEquals("shop", state.query)
        assertEquals(listOf("Shopping"), state.events.map { it.title })
        assertTrue(state.notes.isEmpty())
    }
}
