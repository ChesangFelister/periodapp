package com.example.cyclea.domain

import com.example.cyclea.domain.model.Cycle
import com.example.cyclea.domain.model.DayLog
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.pow
import kotlin.math.sqrt

enum class Regularity { UNKNOWN, VERY_REGULAR, REGULAR, VARIABLE }

/** [typicalCycleDay] is the median cycle day on which this symptom was logged. */
data class SymptomStat(val name: String, val count: Int, val typicalCycleDay: Int?)

data class Insights(
    val cyclesTracked: Int,
    val avgCycle: Double?,
    val avgPeriod: Double?,
    val regularity: Regularity,
    val cycleHistory: List<Int>,
    val topSymptoms: List<SymptomStat>,
)

object InsightsCalculator {
    fun calculate(logs: List<DayLog>, cycles: List<Cycle>): Insights {
        val lengths = cycles.mapNotNull { it.length }.filter { it in 15..60 }
        val avgCycle = if (lengths.isEmpty()) null else lengths.average()
        val sd = if (avgCycle != null && lengths.size >= 2) {
            sqrt(lengths.sumOf { (it - avgCycle).pow(2) } / lengths.size)
        } else null

        val regularity = when {
            sd == null || lengths.size < 3 -> Regularity.UNKNOWN
            sd <= 2.0 -> Regularity.VERY_REGULAR
            sd <= 4.0 -> Regularity.REGULAR
            else -> Regularity.VARIABLE
        }

        val completed = cycles.filter { it.length != null }
        val avgPeriod = if (completed.isEmpty()) null else completed.map { it.periodLength }.average()

        return Insights(
            cyclesTracked = cycles.size,
            avgCycle = avgCycle,
            avgPeriod = avgPeriod,
            regularity = regularity,
            cycleHistory = lengths.takeLast(12),
            topSymptoms = symptomStats(logs, cycles),
        )
    }

    private fun symptomStats(logs: List<DayLog>, cycles: List<Cycle>): List<SymptomStat> {
        val sortedCycles = cycles.sortedBy { it.start }
        val daysBySymptom = mutableMapOf<String, MutableList<Int>>()
        val counts = mutableMapOf<String, Int>()
        for (log in logs) {
            val cycleDay = cycleDayOf(log.date, sortedCycles)
            for (name in log.symptoms) {
                counts[name] = (counts[name] ?: 0) + 1
                if (cycleDay != null) daysBySymptom.getOrPut(name) { mutableListOf() }.add(cycleDay)
            }
        }
        return counts.entries
            .sortedByDescending { it.value }
            .take(6)
            .map { (name, count) ->
                SymptomStat(name, count, daysBySymptom[name]?.let(::median))
            }
    }

    private fun cycleDayOf(date: LocalDate, cycles: List<Cycle>): Int? {
        val cycle = cycles.lastOrNull { !it.start.isAfter(date) } ?: return null
        val day = ChronoUnit.DAYS.between(cycle.start, date).toInt() + 1
        return day.takeIf { it <= 60 }
    }

    private fun median(values: List<Int>): Int = values.sorted()[values.size / 2]
}