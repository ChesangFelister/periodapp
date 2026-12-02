package com.example.cyclea.domain

import com.example.cyclea.domain.model.Cycle
import com.example.cyclea.domain.model.DayLog
import com.example.cyclea.domain.model.FlowLevel
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Derives cycles from daily logs. Logs are the source of truth, so editing
 * any past day automatically corrects history and predictions.
 */
object CycleBuilder {
    /** Flow days at least this many days apart belong to different periods. */
    const val NEW_PERIOD_GAP_DAYS = 3L

    fun build(logs: List<DayLog>): List<Cycle> {
        val flowDays = logs
            .filter { it.flow >= FlowLevel.PERIOD_MIN }
            .map { it.date }
            .distinct()
            .sorted()
        if (flowDays.isEmpty()) return emptyList()

        val periods = mutableListOf<MutableList<LocalDate>>()
        for (day in flowDays) {
            val last = periods.lastOrNull()?.last()
            if (last == null || ChronoUnit.DAYS.between(last, day) >= NEW_PERIOD_GAP_DAYS) {
                periods.add(mutableListOf(day))
            } else {
                periods.last().add(day)
            }
        }

        return periods.mapIndexed { i, p ->
            val nextStart = periods.getOrNull(i + 1)?.first()
            Cycle(
                start = p.first(),
                periodLength = ChronoUnit.DAYS.between(p.first(), p.last()).toInt() + 1,
                length = nextStart?.let { ChronoUnit.DAYS.between(p.first(), it).toInt() },
            )
        }
    }
}