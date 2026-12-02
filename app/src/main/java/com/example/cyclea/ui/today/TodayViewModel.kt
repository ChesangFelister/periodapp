package com.example.cyclea.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cyclea.data.repo.LogRepository
import com.example.cyclea.domain.CycleBuilder
import com.example.cyclea.domain.PredictionEngine
import com.example.cyclea.domain.model.FlowLevel
import com.example.cyclea.domain.model.Prediction
import com.example.cyclea.system.DateTicker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

data class TodayState(
    val today: LocalDate = LocalDate.now(),
    val hasCycles: Boolean = false,
    val cycleDay: Int? = null,
    val expectedLength: Int = PredictionEngine.DEFAULT_CYCLE.toInt(),
    val onPeriod: Boolean = false,
    val prediction: Prediction? = null,
    val loggedToday: Boolean = false,
)

@HiltViewModel
class TodayViewModel @Inject constructor(private val repo: LogRepository) : ViewModel() {

    val state: StateFlow<TodayState> = combine(repo.logs, DateTicker.today()) { logs, today ->
        val cycles = CycleBuilder.build(logs)
        val last = cycles.lastOrNull()
        val prediction = PredictionEngine.predict(cycles)
        val todayLog = logs.firstOrNull { it.date == today }

        val cycleDay = last
            ?.let { ChronoUnit.DAYS.between(it.start, today).toInt() + 1 }
            ?.takeIf { it >= 1 }
        val onPeriod = (todayLog?.flow ?: 0) >= FlowLevel.PERIOD_MIN ||
            (last != null && cycleDay != null && cycleDay <= last.periodLength)

        TodayState(
            today = today,
            hasCycles = last != null,
            cycleDay = cycleDay,
            expectedLength = if (last != null && prediction != null) {
                ChronoUnit.DAYS.between(last.start, prediction.expected).toInt().coerceAtLeast(1)
            } else PredictionEngine.DEFAULT_CYCLE.toInt(),
            onPeriod = onPeriod,
            prediction = prediction,
            loggedToday = todayLog != null,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayState())

    /** One tap: marks today as a period day without touching other logged details. */
    fun startPeriodToday() {
        viewModelScope.launch { markPeriodDay(LocalDate.now()) }
    }

    /** First-run helper: record the last period as [length] medium-flow days from [start]. */
    fun seedLastPeriod(start: LocalDate, length: Int) {
        viewModelScope.launch {
            val today = LocalDate.now()
            for (i in 0 until length) {
                val date = start.plusDays(i.toLong())
                if (date.isAfter(today)) break
                markPeriodDay(date)
            }
        }
    }

    private suspend fun markPeriodDay(date: LocalDate) {
        val day = repo.getDay(date)
        if (day.flow < FlowLevel.PERIOD_MIN) repo.saveDay(day.copy(flow = FlowLevel.MEDIUM))
    }
}
