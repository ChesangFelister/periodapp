package com.example.cyclea.system

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.time.LocalDate

/**
 * Emits today's date and re-emits when it changes (midnight, timezone change, or
 * the phone waking up after sleep), so screens never show a stale "today".
 */
object DateTicker {
    fun today(): Flow<LocalDate> = flow {
        while (true) {
            emit(LocalDate.now())
            delay(60_000)
        }
    }.distinctUntilChanged()
}
