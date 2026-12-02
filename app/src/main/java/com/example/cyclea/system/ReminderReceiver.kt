package com.example.cyclea.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.cyclea.data.prefs.SettingsRepository
import com.example.cyclea.system.ReminderScheduler
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getIntExtra(ReminderScheduler.EXTRA_TYPE, 0)
        val ep = EntryPointAccessors.fromApplication(context.applicationContext, ReceiverEntryPoint::class.java)
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                Notifier.ensureChannel(context)
                val s: SettingsRepository = ep.settings()
                Notifier.show(context, type, s.settings.first().discreetNotifications)
                // The daily nudge re-arms itself for tomorrow.
                if (type == ReminderScheduler.TYPE_DAILY) ep.scheduler().reschedule()
            } finally {
                pending.finish()
            }
        }
    }
}
