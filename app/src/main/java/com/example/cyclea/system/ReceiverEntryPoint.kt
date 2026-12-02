package com.example.cyclea.system

import com.example.cyclea.data.prefs.SettingsRepository
import com.example.cyclea.system.ReminderScheduler
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Lets plain BroadcastReceivers reach Hilt singletons without @AndroidEntryPoint. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface ReceiverEntryPoint {
    fun settings(): SettingsRepository
    fun scheduler(): ReminderScheduler
}
