package com.example.cyclea.domain

import com.example.cyclea.domain.model.Confidence
import com.example.cyclea.domain.model.Cycle
import com.example.cyclea.domain.model.Prediction
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sqrt

/**
 * Predicts the next period as a window, not a single date.
 * Recent cycles weigh more; outliers (<15 or >60 days) are ignored.
 */
object PredictionEngine {
    const val DEFAULT_CYCLE = 28L
    private const val MIN_HISTORY = 3
    private const val MAX_HISTORY = 12

    fun predict(cycles: List<Cycle>): Prediction? {
        val last = cycles.lastOrNull() ?: return null
        val lengths = cycles.mapNotNull { it.length }
            .filter { it in 15..60 }
            .takeLast(MAX_HISTORY)

        if (lengths.size < MIN_HISTORY) {
            val expected = last.start.plusDays(DEFAULT_CYCLE)
            return Prediction(
                earliest = expected.minusDays(3),
                expected = expected,
                latest = expected.plusDays(3),
                confidence = Confidence.LOW,
                basedOnCycles = lengths.size,
            )
        }

        val weights = lengths.indices.map { it + 1.0 }
        val mean = lengths.zip(weights).sumOf { (l, w) -> l * w } / weights.sum()
        val sd = sqrt(lengths.sumOf { (it - mean).pow(2) } / lengths.size)

        val spread = max(1, ceil(sd).toInt()).toLong()
        val expected = last.start.plusDays(mean.roundToLong())
        return Prediction(
            earliest = expected.minusDays(spread),
            expected = expected,
            latest = expected.plusDays(spread),
            confidence = when {
                lengths.size >= 6 && sd <= 2.0 -> Confidence.HIGH
                sd <= 4.0 -> Confidence.MEDIUM
                else -> Confidence.LOW
            },
            basedOnCycles = lengths.size,
        )
    }
}