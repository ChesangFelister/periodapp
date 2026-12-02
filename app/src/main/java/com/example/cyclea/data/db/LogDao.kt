package com.example.cyclea.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
abstract class LogDao {
    @Query("SELECT * FROM day_log ORDER BY date")
    abstract fun observeLogs(): Flow<List<DayLogEntity>>

    @Query("SELECT ds.date AS date, s.name AS name FROM day_symptom ds JOIN symptom s ON s.id = ds.symptomId")
    abstract fun observeDaySymptomNames(): Flow<List<DaySymptomName>>

    @Query("SELECT * FROM symptom ORDER BY isCustom, name")
    abstract fun observeSymptoms(): Flow<List<SymptomEntity>>

    @Query("SELECT * FROM day_log WHERE date = :date")
    abstract suspend fun getLog(date: LocalDate): DayLogEntity?

    @Query("SELECT s.name FROM day_symptom ds JOIN symptom s ON s.id = ds.symptomId WHERE ds.date = :date")
    abstract suspend fun symptomNamesFor(date: LocalDate): List<String>

    @Query("SELECT * FROM symptom WHERE name = :name COLLATE NOCASE LIMIT 1")
    abstract suspend fun symptomByName(name: String): SymptomEntity?

    @Query("SELECT COUNT(*) FROM symptom")
    abstract suspend fun symptomCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertSymptom(symptom: SymptomEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertSymptoms(symptoms: List<SymptomEntity>)

    @Upsert
    abstract suspend fun upsertLog(entity: DayLogEntity)

    @Query("DELETE FROM day_log WHERE date = :date")
    abstract suspend fun deleteLog(date: LocalDate)

    @Query("DELETE FROM day_symptom WHERE date = :date")
    abstract suspend fun clearSymptoms(date: LocalDate)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertDaySymptoms(items: List<DaySymptomEntity>)

    @Query("DELETE FROM day_log")
    abstract suspend fun deleteAllLogs()

    @Query("DELETE FROM day_symptom")
    abstract suspend fun deleteAllDaySymptoms()

    @Transaction
    open suspend fun replaceDay(entity: DayLogEntity, symptomIds: List<Long>) {
        upsertLog(entity)
        clearSymptoms(entity.date)
        if (symptomIds.isNotEmpty()) {
            insertDaySymptoms(symptomIds.map { DaySymptomEntity(entity.date, it) })
        }
    }

    @Transaction
    open suspend fun removeDay(date: LocalDate) {
        deleteLog(date)
        clearSymptoms(date)
    }

    @Transaction
    open suspend fun wipe() {
        deleteAllDaySymptoms()
        deleteAllLogs()
    }
}
