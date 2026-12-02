package com.example.cyclea.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.cyclea.data.prefs.SettingsRepository
import com.example.cyclea.data.repo.LogRepository
import com.example.cyclea.domain.CycleBuilder
import com.example.cyclea.domain.PredictionEngine
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Uses inexact alarms: a reminder arriving a few minutes late is fine,
 * and it avoids the exact-alarm permission entirely.
 */
@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val logs: LogRepository,
    private val settings: SettingsRepository,
) {
    private val alarms get() = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    suspend fun reschedule() {
        val s = settings.settings.first()
        listOf(TYPE_SOON, TYPE_LATE, TYPE_DAILY).forEach { alarms.cancel(pending(it)) }

        if (s.periodReminders) {
            val prediction = PredictionEngine.predict(CycleBuilder.build(logs.snapshot()))
            if (prediction != null) {
                schedule(TYPE_SOON, prediction.earliest.minusDays(1).atTime(9, 0))
                schedule(TYPE_LATE, prediction.latest.plusDays(1).atTime(9, 0))
            }
        }
        if (s.dailyNudge) {
            var at = LocalDate.now().atTime(s.nudgeHour, 0)
            if (!at.isAfter(LocalDateTime.now())) at = at.plusDays(1)
            schedule(TYPE_DAILY, at)
        }
    }

    private fun schedule(type: Int, at: LocalDateTime) {
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (millis <= System.currentTimeMillis()) return
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pending(type))
    }

    private fun pending(type: Int): PendingIntent = PendingIntent.getBroadcast(
        ctx, type,
        Intent(ctx, ReminderReceiver::class.java).putExtra(EXTRA_TYPE, type),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    companion object {
        const val EXTRA_TYPE = "type"
        const val TYPE_SOON = 1
        const val TYPE_LATE = 2
        const val TYPE_DAILY = 3
    }
}
