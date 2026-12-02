package com.example.cyclea.data.repo

import com.example.cyclea.data.db.DayLogEntity
import com.example.cyclea.data.db.LogDao
import com.example.cyclea.data.db.SymptomEntity
import com.example.cyclea.domain.model.DayLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LogRepository @Inject constructor(private val dao: LogDao) {

    val logs: Flow<List<DayLog>> = combine(dao.observeLogs(), dao.observeDaySymptomNames()) { logs, names ->
        val byDate = names.groupBy({ it.date }, { it.name }).mapValues { it.value.toSet() }
        logs.map { DayLog(it.date, it.flow, it.mood, it.energy, it.notes, byDate[it.date].orEmpty()) }
    }

    val symptomNames: Flow<List<String>> = dao.observeSymptoms().map { list -> list.map { it.name } }

    suspend fun ensureSeeded() {
        if (dao.symptomCount() == 0) {
            dao.insertSymptoms(DEFAULT_SYMPTOMS.map { SymptomEntity(name = it, isCustom = false) })
        }
    }

    suspend fun getDay(date: LocalDate): DayLog {
        val e = dao.getLog(date) ?: return DayLog(date)
        return DayLog(date, e.flow, e.mood, e.energy, e.notes, dao.symptomNamesFor(date).toSet())
    }

    /** Saves the day, or removes it when nothing is logged. */
    suspend fun saveDay(log: DayLog) {
        if (log.isEmpty) {
            dao.removeDay(log.date)
            return
        }
        val ids = log.symptoms.map { ensureSymptom(it) }
        dao.replaceDay(DayLogEntity(log.date, log.flow, log.mood, log.energy, log.notes), ids)
    }

    suspend fun addSymptom(name: String) {
        ensureSymptom(name)
    }

    suspend fun importLogs(logs: List<DayLog>) = logs.forEach { saveDay(it) }

    suspend fun deleteAll() = dao.wipe()

    suspend fun snapshot(): List<DayLog> = logs.first()

    private suspend fun ensureSymptom(raw: String): Long {
        val name = sanitize(raw)
        dao.symptomByName(name)?.let { return it.id }
        val id = dao.insertSymptom(SymptomEntity(name = name, isCustom = true))
        return if (id != -1L) id else dao.symptomByName(name)!!.id
    }

    companion object {
        val DEFAULT_SYMPTOMS = listOf(
            "Cramps", "Headache", "Bloating", "Back pain", "Breast tenderness",
            "Fatigue", "Nausea", "Acne", "Cravings", "Trouble sleeping",
        )

        /** Commas and semicolons would break the CSV symptom column. */
        fun sanitize(name: String) = name.replace(Regex("[,;\"\\n\\r]"), " ").trim().take(40)
    }
}
