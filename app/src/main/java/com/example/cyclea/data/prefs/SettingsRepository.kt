package com.example.cyclea.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "settings")

data class AppSettings(
    val lockEnabled: Boolean = false,
    val secureScreen: Boolean = true,
    val discreetNotifications: Boolean = true,
    val periodReminders: Boolean = false,
    val dailyNudge: Boolean = false,
    val nudgeHour: Int = 20,
)

object SettingKeys {
    val LOCK = booleanPreferencesKey("lock_enabled")
    val SECURE = booleanPreferencesKey("secure_screen")
    val DISCREET = booleanPreferencesKey("discreet_notifications")
    val PERIOD_REMINDERS = booleanPreferencesKey("period_reminders")
    val DAILY_NUDGE = booleanPreferencesKey("daily_nudge")
    val NUDGE_HOUR = intPreferencesKey("nudge_hour")
}

@Singleton
class SettingsRepository @Inject constructor(@ApplicationContext private val ctx: Context) {

    val settings: Flow<AppSettings> = ctx.dataStore.data.map { p ->
        val d = AppSettings()
        AppSettings(
            lockEnabled = p[SettingKeys.LOCK] ?: d.lockEnabled,
            secureScreen = p[SettingKeys.SECURE] ?: d.secureScreen,
            discreetNotifications = p[SettingKeys.DISCREET] ?: d.discreetNotifications,
            periodReminders = p[SettingKeys.PERIOD_REMINDERS] ?: d.periodReminders,
            dailyNudge = p[SettingKeys.DAILY_NUDGE] ?: d.dailyNudge,
            nudgeHour = p[SettingKeys.NUDGE_HOUR] ?: d.nudgeHour,
        )
    }

    suspend fun <T> set(key: Preferences.Key<T>, value: T) {
        ctx.dataStore.edit { it[key] = value }
    }
}
