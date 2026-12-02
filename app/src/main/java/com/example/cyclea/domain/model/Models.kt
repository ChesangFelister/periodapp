package com.example.cyclea.domain.model

import java.time.LocalDate

object FlowLevel {
    const val NONE = 0
    const val SPOTTING = 1
    const val LIGHT = 2
    const val MEDIUM = 3
    const val HEAVY = 4

    /** Minimum flow that counts as a period day. Spotting alone does not start a period. */
    const val PERIOD_MIN = LIGHT

    val labels = listOf("None", "Spotting", "Light", "Medium", "Heavy")
}

data class DayLog(
    val date: LocalDate,
    val flow: Int = FlowLevel.NONE,
    val mood: Int? = null,      // 1..5
    val energy: Int? = null,    // 1..5
    val notes: String = "",
    val symptoms: Set<String> = emptySet(),
) {
    val isEmpty: Boolean
        get() = flow == FlowLevel.NONE && mood == null && energy == null &&
                notes.isBlank() && symptoms.isEmpty()
}

/** A cycle starts on the first day of a period. [length] is null for the in-progress cycle. */
data class Cycle(val start: LocalDate, val periodLength: Int, val length: Int?)

enum class Confidence { LOW, MEDIUM, HIGH }

data class Prediction(
    val earliest: LocalDate,
    val expected: LocalDate,
    val latest: LocalDate,
    val confidence: Confidence,
    val basedOnCycles: Int,
) {
    operator fun contains(date: LocalDate): Boolean =
        !date.isBefore(earliest) && !date.isAfter(latest)
}