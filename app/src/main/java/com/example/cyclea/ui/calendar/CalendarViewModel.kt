package com.example.cyclea.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cyclea.data.repo.LogRepository
import com.example.cyclea.domain.CycleBuilder
import com.example.cyclea.domain.PredictionEngine
import com.example.cyclea.domain.model.DayLog
import com.example.cyclea.domain.model.Prediction
import com.example.cyclea.system.DateTicker
import kotlin.math.roundToInt
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class CalendarState(
    val month: YearMonth = YearMonth.now(),
    val logs: Map<LocalDate, DayLog> = emptyMap(),
    val prediction: Prediction? = null,
    val predictedPeriodDays: Set<LocalDate> = emptySet(),
    val today: LocalDate = LocalDate.now(),
)

@HiltViewModel
class CalendarViewModel @Inject constructor(repo: LogRepository) : ViewModel() {
    private val month = MutableStateFlow(YearMonth.now())

    val state: StateFlow<CalendarState> = combine(repo.logs, month, DateTicker.today()) { logs, m, today ->
        val cycles = CycleBuilder.build(logs)
        val prediction = PredictionEngine.predict(cycles)
        val avgPeriod = cycles.filter { it.length != null }
            .map { it.periodLength }
            .takeIf { it.isNotEmpty() }
            ?.average()?.roundToInt()?.coerceIn(2, 10) ?: 5
        CalendarState(
            month = m,
            logs = logs.associateBy { it.date },
            prediction = prediction,
            predictedPeriodDays = prediction?.let { p ->
                (0 until avgPeriod).map { p.expected.plusDays(it.toLong()) }.toSet()
            }.orEmpty(),
            today = today,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarState())

    fun previous() = month.update { it.minusMonths(1) }
    fun next() = month.update { it.plusMonths(1) }
    fun thisMonth() { month.value = YearMonth.now() }
}
