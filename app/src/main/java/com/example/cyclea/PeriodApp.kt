package com.example.cyclea

import android.app.Application
import com.example.cyclea.data.prefs.SettingsRepository
import com.example.cyclea.data.repo.LogRepository
import com.example.cyclea.system.Notifier
import com.example.cyclea.system.ReminderScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class PeriodApp : Application() {
    @Inject lateinit var repo: LogRepository
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var scheduler: ReminderScheduler

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @OptIn(FlowPreview::class)
    override fun onCreate() {
        super.onCreate()
        Notifier.ensureChannel(this)
        scope.launch { repo.ensureSeeded() }

        // Whenever flow days or reminder settings change, rebuild the alarms.
        scope.launch {
            combine(repo.logs, settings.settings) { logs, s -> logs.map { it.date to it.flow } to s }
                .distinctUntilChanged()
                .debounce(1_000)
                .collect { scheduler.reschedule() }
        }
    }
}
