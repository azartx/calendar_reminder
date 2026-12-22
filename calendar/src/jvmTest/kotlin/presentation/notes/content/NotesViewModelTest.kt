package com.solo4.calendarreminder.calendar.presentation.notes.content

import com.solo4.calendarreminder.calendar.data.repository.notes.NotesRepository
import com.solo4.calendarreminder.calendar.presentation.notes.content.mapper.NotesHistoryMapper
import com.solo4.calendarreminder.calendar.presentation.notes.content.model.HistoryListItem
import com.solo4.calendarreminder.calendar.presentation.notes.content.state.NotesSaveStatus
import com.solo4.calendarreminder.data.database.dao.NotesDao
import com.solo4.calendarreminder.data.database.entity.NotesDraftEntity
import com.solo4.calendarreminder.data.database.entity.NotesHistoryEntity
import com.solo4.core.calendar.JvmCalendar
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class NotesViewModelTest {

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

    @Test
    fun autosave_savesDraftAfterDebounce() = runViewModelTest {
        val dao = FakeNotesDao()
        val viewModel = createViewModel(dao)
        advanceUntilIdle()

        viewModel.onTextChanged("Draft text")
        assertEquals("", dao.draft)

        advanceUntilIdle()

        assertEquals("Draft text", dao.draft)
        assertEquals(NotesSaveStatus.Idle, viewModel.screenState.value.saveStatus)
    }

    @Test
    fun saveToHistory_clearsDraftAndAddsHistoryItem() = runViewModelTest {
        val dao = FakeNotesDao()
        val viewModel = createViewModel(dao)
        advanceUntilIdle()

        viewModel.onTextChanged("Buy milk")
        advanceUntilIdle()
        viewModel.onAddToHistoryClick()
        viewModel.onSaveToHistoryConfirmed()
        advanceUntilIdle()

        val state = viewModel.screenState.value
        assertEquals("", state.text)
        assertEquals("", dao.draft)
        assertEquals(1, dao.history.size)
        val entries = state.historyItems.filterIsInstance<HistoryListItem.Entry>()
        assertEquals(listOf("Buy milk"), entries.map { it.title })
    }

    @Test
    fun deleteAndUndo_restoresNoteWithSameId() = runViewModelTest {
        val dao = FakeNotesDao()
        val saved = dao.insertHistory(
            NotesHistoryEntity(
                title = "Note",
                text = "Note",
                createdAtMillis = 1_000L,
            )
        )
        val viewModel = createViewModel(dao)
        advanceUntilIdle()

        viewModel.deleteHistory(saved)
        advanceUntilIdle()
        assertTrue(dao.history.isEmpty())
        assertNotNull(viewModel.screenState.value.deletedNote)

        viewModel.undoDelete()
        advanceUntilIdle()
        assertEquals(setOf(saved), dao.history.keys)
        assertNull(viewModel.screenState.value.deletedNote)
    }

    private fun createViewModel(dao: FakeNotesDao): NotesViewModel {
        val calendar = JvmCalendar()
        return NotesViewModel(
            notesRepository = NotesRepository(dao, testDispatcher as CoroutineDispatcher),
            historyMapper = NotesHistoryMapper(calendar),
            calendar = calendar,
        )
    }

    private class FakeNotesDao : NotesDao {
        var draft: String = ""
        val history = linkedMapOf<Long, NotesHistoryEntity>()
        private val historyFlow = MutableStateFlow<List<NotesHistoryEntity>>(emptyList())
        private var nextId = 1L

        private fun notifyHistoryChanged() {
            historyFlow.value = history.values.toList()
        }

        override suspend fun getDraftText(id: Int): String? = draft.takeIf { it.isNotEmpty() }

        override suspend fun upsertDraft(draft: NotesDraftEntity) {
            this.draft = draft.text
        }

        override suspend fun getHistoryPage(
            query: String,
            isCompleted: Boolean?,
            limit: Int,
            offset: Int,
        ): List<NotesHistoryEntity> {
            return filter(query, isCompleted).drop(offset).take(limit)
        }

        override fun observeHistoryPage(
            query: String,
            isCompleted: Boolean?,
            limit: Int,
        ): Flow<List<NotesHistoryEntity>> {
            return historyFlow.map { list ->
                list.filter { entity ->
                    val matchesQuery = query.isBlank() ||
                        entity.title.contains(query, ignoreCase = true) ||
                        entity.text.contains(query, ignoreCase = true)
                    val matchesFilter = isCompleted == null || entity.isCompleted == isCompleted
                    matchesQuery && matchesFilter
                }
                    .sortedWith(compareByDescending<NotesHistoryEntity> { it.createdAtMillis }.thenByDescending { it.id })
                    .take(limit)
            }
        }

        private fun filter(query: String, isCompleted: Boolean?): List<NotesHistoryEntity> {
            return history.values
                .filter { entity ->
                    val matchesQuery = query.isBlank() ||
                        entity.title.contains(query, ignoreCase = true) ||
                        entity.text.contains(query, ignoreCase = true)
                    val matchesFilter = isCompleted == null || entity.isCompleted == isCompleted
                    matchesQuery && matchesFilter
                }
                .sortedWith(compareByDescending<NotesHistoryEntity> { it.createdAtMillis }.thenByDescending { it.id })
        }

        override suspend fun insertHistory(entity: NotesHistoryEntity): Long {
            val id = nextId++
            history[id] = entity.copy(id = id)
            notifyHistoryChanged()
            return id
        }

        override suspend fun insertHistoryWithId(entity: NotesHistoryEntity): Long {
            history[entity.id] = entity
            if (entity.id >= nextId) nextId = entity.id + 1
            notifyHistoryChanged()
            return entity.id
        }

        override suspend fun getHistoryById(id: Long): NotesHistoryEntity? = history[id]

        override suspend fun getAllHistory(): List<NotesHistoryEntity> = history.values.toList()

        override suspend fun searchHistory(query: String, limit: Int): List<NotesHistoryEntity> {
            return filter(query, null).take(limit)
        }

        override suspend fun updateHistory(
            id: Long,
            title: String,
            text: String,
            isCompleted: Boolean,
            dayId: Long?,
            tags: String,
            color: String,
        ) {
            val current = history[id] ?: return
            history[id] = current.copy(
                title = title,
                text = text,
                isCompleted = isCompleted,
                dayId = dayId,
                tags = tags,
                color = color,
            )
            notifyHistoryChanged()
        }

        override fun observeHistoryByDay(dayId: Long): Flow<List<NotesHistoryEntity>> {
            return historyFlow.map { list ->
                list.filter { it.dayId == dayId }
                    .sortedWith(compareByDescending<NotesHistoryEntity> { it.createdAtMillis }.thenByDescending { it.id })
            }
        }

        override suspend fun setHistoryCompleted(id: Long, isCompleted: Boolean) {
            val current = history[id] ?: return
            history[id] = current.copy(isCompleted = isCompleted)
            notifyHistoryChanged()
        }

        override suspend fun setHistoryFavourite(id: Long, isFavourite: Boolean) {
            history[id]?.let { entity ->
                history[id] = entity.copy(isFavourite = isFavourite)
                notifyHistoryChanged()
            }
        }

        override suspend fun deleteHistory(id: Long) {
            history.remove(id)
            notifyHistoryChanged()
        }

        override suspend fun clearHistory() {
            history.clear()
            notifyHistoryChanged()
        }

        override suspend fun clearDraft() {
            draft = ""
        }
    }
}
