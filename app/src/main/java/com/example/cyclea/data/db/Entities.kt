package com.example.cyclea.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "day_log")
data class DayLogEntity(
    @PrimaryKey val date: LocalDate,
    val flow: Int,
    val mood: Int?,
    val energy: Int?,
    val notes: String,
)

@Entity(tableName = "symptom", indices = [Index(value = ["name"], unique = true)])
data class SymptomEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isCustom: Boolean,
)

@Entity(tableName = "day_symptom", primaryKeys = ["date", "symptomId"])
data class DaySymptomEntity(
    val date: LocalDate,
    val symptomId: Long,
    val severity: Int = 1,
)

/** Join projection used to attach symptom names to days. */
data class DaySymptomName(val date: LocalDate, val name: String)
