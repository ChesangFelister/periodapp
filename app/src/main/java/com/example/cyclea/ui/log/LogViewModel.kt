package com.example.cyclea.ui.log

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cyclea.data.repo.LogRepository
import com.example.cyclea.domain.model.DayLog
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class LogUiState(
    val day: DayLog,
    val symptoms: List<String> = emptyList(),
    val loaded: Boolean = false,
)

@HiltViewModel
class LogViewModel @Inject constructor(
    private val repo: LogRepository,
    handle: SavedStateHandle,
) : ViewModel() {

    val date: LocalDate = LocalDate.ofEpochDay(handle.get<Long>("epochDay") ?: LocalDate.now().toEpochDay())

    private val day = MutableStateFlow(DayLog(date))
    private val loaded = MutableStateFlow(false)

    /** Conflated, sequential queue: every edit is saved, in order, with no Save button. */
    private val saves = Channel<DayLog>(Channel.CONFLATED)

    val ui: StateFlow<LogUiState> = combine(day, repo.symptomNames, loaded) { d, names, l ->
        LogUiState(d, names, l)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LogUiState(DayLog(date)))

    init {
        viewModelScope.launch {
            day.value = repo.getDay(date)
            loaded.value = true
        }
        viewModelScope.launch { for (d in saves) repo.saveDay(d) }
    }

    fun setFlow(level: Int) = edit { it.copy(flow = level) }
    fun setMood(value: Int?) = edit { it.copy(mood = value) }
    fun setEnergy(value: Int?) = edit { it.copy(energy = value) }
    fun setNotes(text: String) = edit { it.copy(notes = text) }

    /** Wipes everything logged for this day (the repository then deletes the row). */
    fun clearDay() = edit { DayLog(date) }

    fun toggleSymptom(name: String) = edit {
        it.copy(symptoms = if (name in it.symptoms) it.symptoms - name else it.symptoms + name)
    }

    fun addSymptom(raw: String) {
        val name = LogRepository.sanitize(raw)
        if (name.isEmpty()) return
        viewModelScope.launch {
            repo.addSymptom(name)
            edit { it.copy(symptoms = it.symptoms + name) }
        }
    }

    private fun edit(transform: (DayLog) -> DayLog) {
        if (!loaded.value) return
        day.update(transform)
        saves.trySend(day.value)
    }
}
