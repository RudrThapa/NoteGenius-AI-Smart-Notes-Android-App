package com.rudroid.notegenius

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rudroid.notegenius.data.local.NoteEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class NoteFilter {
    All,
    Pinned,
    Reminders
}

data class UiState(
    val notes: List<NoteEntity> = emptyList(),
    val selectedNote: NoteEntity? = null,
    val search: String = "",
    val filter: NoteFilter = NoteFilter.All,
    val screen: Screen = Screen.Home,
    val isDarkMode: Boolean = false,
    val apiKey: String = "",
    val message: String? = null,
    val deletedNote: NoteEntity? = null,
    val isBusy: Boolean = false
)

enum class Screen {
    Home,
    Detail,
    Editor,
    Settings
}

class MainViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val container = (application as NoteGeniusApp).container

    private val _state = MutableStateFlow(
        UiState(
            isDarkMode = container.settingsRepository.isDarkMode(),
            apiKey = container.settingsRepository.apiKey()
        )
    )

    val state: StateFlow<UiState> = _state.asStateFlow()

    private var notesJob: Job? = null

    init {
        observeNotes("")
    }

    fun navigate(screen: Screen) {
        _state.value = _state.value.copy(
            screen = screen,
            message = null
        )
    }

    fun edit(note: NoteEntity?) {
        _state.value = _state.value.copy(
            selectedNote = note,
            screen = Screen.Editor,
            message = null
        )
    }

    fun openNote(note: NoteEntity) {
        _state.value = _state.value.copy(
            selectedNote = note,
            screen = Screen.Detail,
            message = null
        )
    }

    fun setFilter(filter: NoteFilter) {
        _state.value = _state.value.copy(
            filter = filter
        )
    }


    fun updateSearch(query: String) {
        _state.value = _state.value.copy(
            search = query
        )

        observeNotes(query)
    }

    fun saveNote(
        title: String,
        content: String,
        reminderTime: Long?
    ) {
        viewModelScope.launch {
            val existing = _state.value.selectedNote

            if (reminderTime != null && reminderTime <= System.currentTimeMillis()) {
                _state.value = _state.value.copy(
                    message = "Choose a future reminder time."
                )
                return@launch
            }

            val note = (existing ?: NoteEntity(title = "", content = "")).copy(
                title = title.trim().ifBlank { "Untitled" },
                content = content.trim(),
                timestamp = System.currentTimeMillis(),
                reminderTime = reminderTime
            )

            val saved = container.noteRepository.save(note)

            if (reminderTime != null) {
                container.reminderScheduler.schedule(saved)
            }

            _state.value = _state.value.copy(
                selectedNote = null,
                screen = Screen.Home,
                message = "Note saved."
            )
        }
    }

    fun clearReminder(note: NoteEntity?) {
        viewModelScope.launch {
            if (note == null) return@launch

            container.reminderScheduler.cancel(note.noteId)

            val updated = note.copy(
                reminderTime = null,
                timestamp = System.currentTimeMillis()
            )

            container.noteRepository.save(updated)

            _state.value = _state.value.copy(
                selectedNote = updated,
                message = "Reminder cleared."
            )
        }
    }


    fun delete(note: NoteEntity) {
        viewModelScope.launch {
            container.reminderScheduler.cancel(note.noteId)
            container.noteRepository.delete(note)

            _state.value = _state.value.copy(
                deletedNote = note,
                message = "Note deleted."
            )
        }
    }

    fun restoreDeletedNote() {
        viewModelScope.launch {
            val note = _state.value.deletedNote ?: return@launch

            val restored = container.noteRepository.save(
                note.copy(
                    timestamp = System.currentTimeMillis()
                )
            )

            if (restored.reminderTime != null) {
                container.reminderScheduler.schedule(restored)
            }

            _state.value = _state.value.copy(
                deletedNote = null,
                selectedNote = null,
                screen = Screen.Home,
                message = "Note restored."
            )
        }
    }


    fun togglePin(note: NoteEntity) {
        viewModelScope.launch {
            container.noteRepository.save(
                note.copy(
                    isPinned = !note.isPinned,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    fun generateSummary(note: NoteEntity) {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                isBusy = true,
                selectedNote = note,
                screen = Screen.Detail
            )

            container.aiSummaryService
                .summarize(note.content, _state.value.apiKey)
                .onSuccess { summary ->
                    val saved = note.copy(
                        summary = summary,
                        timestamp = System.currentTimeMillis()
                    )

                    container.noteRepository.save(saved)

                    _state.value = _state.value.copy(
                        selectedNote = saved,
                        isBusy = false,
                        screen = Screen.Detail,
                        message = "Summary generated."
                    )

                }
                .onFailure { error ->
                    _state.value = _state.value.copy(
                        isBusy = false
                    )

                    showError(error)
                }
        }
    }


    fun setDarkMode(enabled: Boolean) {
        container.settingsRepository.setDarkMode(enabled)

        _state.value = _state.value.copy(
            isDarkMode = enabled
        )
    }


    fun setApiKey(value: String) {
        container.settingsRepository.setApiKey(value)

        _state.value = _state.value.copy(
            apiKey = value
        )
    }


    fun sharePdf(note: NoteEntity): Intent {
        val file = container.pdfExporter.export(note)

        _state.value = _state.value.copy(
            message = "PDF exported."
        )

        return Intent.createChooser(
            container.pdfExporter.shareIntent(file),
            "Share note PDF"
        )
    }

    fun clearMessage() {
        _state.value = _state.value.copy(
            message = null
        )
    }

    private fun observeNotes(search: String) {
        notesJob?.cancel()

        notesJob = viewModelScope.launch {
            container.noteRepository
                .observeNotes(search)
                .collect { notes ->
                    _state.value = _state.value.copy(
                        notes = notes
                    )
                }
        }
    }

    private fun showError(error: Throwable) {
        _state.value = _state.value.copy(
            message = error.message ?: "Something went wrong."
        )
    }
}
