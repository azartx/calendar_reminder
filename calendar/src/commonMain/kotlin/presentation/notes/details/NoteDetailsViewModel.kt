package com.solo4.calendarreminder.calendar.presentation.notes.details

import com.solo4.calendarreminder.calendar.data.model.NotesHistory
import com.solo4.calendarreminder.calendar.data.repository.notes.NotesRepository
import com.solo4.calendarreminder.calendar.data.repository.notes.historyTitleFrom
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.formatDateIdToDayMillis
import com.solo4.calendarreminder.calendar.presentation.calendar.content.utils.getFormattedDateId
import com.solo4.calendarreminder.calendar.presentation.notes.content.mapper.NotesHistoryMapper
import com.solo4.calendarreminder.calendar.presentation.notes.details.state.NoteDetailsScreenState
import com.solo4.calendarreminder.calendar.utils.parseTags
import com.solo4.core.calendar.CalendarWrapper
import com.solo4.core.calendar.model.ItemColor
import com.solo4.core.mvi.decompose.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class NoteDetailsViewModel(
    private val historyId: Long,
    private val notesRepository: NotesRepository,
    private val historyMapper: NotesHistoryMapper,
    private val calendar: CalendarWrapper,
) : ViewModel() {

    private val _screenState = MutableStateFlow(NoteDetailsScreenState())
    val screenState = _screenState.asStateFlow()

    private var onBackListener = {}

    init {
        viewModelScope.launch { loadNote() }
    }

    fun registerOnBackEvent(callback: () -> Unit) {
        onBackListener = callback
    }

    fun onEditedTextChanged(value: String) {
        _screenState.update { it.copy(editedText = value) }
    }

    fun onEditedTagsChanged(value: String) {
        _screenState.update { it.copy(editedTags = value) }
    }

    fun onColorSelected(color: ItemColor) {
        val note = _screenState.value.note ?: return
        viewModelScope.launch {
            val updated = note.copy(color = color)
            notesRepository.updateHistory(updated)
            _screenState.update { state ->
                state.copy(note = updated)
            }
        }
    }

    fun onEditClicked() {
        val note = _screenState.value.note ?: return
        _screenState.update {
            it.copy(
                isEditMode = true,
                editedText = note.text,
                editedTags = note.tags.joinToString(", "),
            )
        }
    }

    fun onEditSaved() {
        val state = _screenState.value
        val note = state.note ?: return
        val newText = state.editedText
        val newTags = parseTags(state.editedTags)
        viewModelScope.launch {
            val updated = note.copy(
                title = historyTitleFrom(newText),
                text = newText,
                tags = newTags,
            )
            notesRepository.updateHistory(updated)
            _screenState.update {
                it.copy(
                    note = updated,
                    isEditMode = false,
                    editedText = newText,
                    editedTags = newTags.joinToString(", "),
                )
            }
        }
    }

    fun onChecklistItemToggled(lineIndex: Int) {
        val state = _screenState.value
        val note = state.note ?: return
        val lines = note.text.split('\n').toMutableList()
        if (lineIndex !in lines.indices) return
        val updatedLine = toggleChecklistLine(lines[lineIndex])
        if (updatedLine == lines[lineIndex]) return
        lines[lineIndex] = updatedLine
        val newText = lines.joinToString("\n")
        viewModelScope.launch {
            val updated = note.copy(
                title = historyTitleFrom(newText),
                text = newText,
            )
            notesRepository.updateHistory(updated)
            _screenState.update {
                it.copy(note = updated, editedText = newText)
            }
        }
    }

    fun onCompletedChanged(isCompleted: Boolean) {
        val note = _screenState.value.note ?: return
        viewModelScope.launch {
            notesRepository.setHistoryCompleted(note.id, isCompleted)
            _screenState.update {
                it.copy(note = note.copy(isCompleted = isCompleted))
            }
        }
    }

    fun onFavouriteToggle() {
        val note = _screenState.value.note ?: return
        val newValue = !note.isFavourite
        viewModelScope.launch {
            notesRepository.setHistoryFavourite(note.id, newValue)
            _screenState.update { state ->
                state.copy(note = state.note?.copy(isFavourite = newValue))
            }
        }
    }

    fun onPinToDayPicked(datePickerUtcMillis: Long) {
        val note = _screenState.value.note ?: return
        val dayStart = calendar.fromDatePickerMillis(datePickerUtcMillis)
        val dayId = getFormattedDateId(
            day = calendar.dayOfMonthOf(dayStart),
            month = calendar.monthOf(dayStart),
            year = calendar.yearOf(dayStart),
        )
        updatePinnedDay(note, dayId)
    }

    fun onUnpinFromDay() {
        val note = _screenState.value.note ?: return
        updatePinnedDay(note, null)
    }

    private fun updatePinnedDay(note: NotesHistory, dayId: Long?) {
        viewModelScope.launch {
            val updated = note.copy(dayId = dayId)
            notesRepository.updateHistory(updated)
            _screenState.update {
                it.copy(
                    note = updated,
                    pinnedDayPickerMillis = dayId?.let(::pickerMillisForDay),
                )
            }
        }
    }

    private fun pickerMillisForDay(dayId: Long): Long {
        return calendar.toDatePickerMillis(calendar.formatDateIdToDayMillis(dayId))
    }

    fun onDeleteClicked() {
        _screenState.update { it.copy(isDeleteDialogVisible = true) }
    }

    fun onDeleteDismissed() {
        _screenState.update { it.copy(isDeleteDialogVisible = false) }
    }

    fun onDeleteConfirmed() {
        viewModelScope.launch {
            notesRepository.deleteHistory(historyId)
            _screenState.update { it.copy(isDeleteDialogVisible = false) }
            onBackListener.invoke()
        }
    }

    private suspend fun loadNote() {
        val note = notesRepository.getHistoryById(historyId)
        if (note == null) {
            onBackListener.invoke()
            return
        }
        _screenState.update {
            it.copy(
                isLoading = false,
                note = note,
                formattedDate = historyMapper.formatDateTime(note.createdAtMillis),
                editedText = note.text,
                editedTags = note.tags.joinToString(", "),
                pinnedDayPickerMillis = note.dayId?.let(::pickerMillisForDay),
            )
        }
    }
}
