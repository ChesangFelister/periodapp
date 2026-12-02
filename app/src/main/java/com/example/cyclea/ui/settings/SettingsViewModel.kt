package com.example.cyclea.ui.settings

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cyclea.data.export.BackupCrypto
import com.example.cyclea.data.export.CsvCodec
import com.example.cyclea.data.prefs.AppSettings
import com.example.cyclea.data.prefs.SettingKeys
import com.example.cyclea.data.prefs.SettingsRepository
import com.example.cyclea.data.repo.LogRepository
import com.example.cyclea.system.LockState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val settingsRepo: SettingsRepository,
    private val logs: LogRepository,
    private val lockState: LockState,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepo.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    private val _events = Channel<String>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private fun <T> set(key: Preferences.Key<T>, value: T) {
        viewModelScope.launch { settingsRepo.set(key, value) }
    }

    fun setLock(on: Boolean) {
        if (on) lockState.unlock() // the user is already inside the app
        set(SettingKeys.LOCK, on)
    }
    fun setSecureScreen(on: Boolean) = set(SettingKeys.SECURE, on)
    fun setDiscreet(on: Boolean) = set(SettingKeys.DISCREET, on)
    fun setPeriodReminders(on: Boolean) = set(SettingKeys.PERIOD_REMINDERS, on)
    fun setDailyNudge(on: Boolean) = set(SettingKeys.DAILY_NUDGE, on)

    fun exportCsv(uri: Uri) = io("Couldn't export") {
        write(uri, CsvCodec.encode(logs.snapshot()).toByteArray())
        "Exported"
    }

    fun importCsv(uri: Uri) = io("Couldn't read that file") {
        val imported = CsvCodec.decode(String(read(uri)))
        logs.importLogs(imported)
        "Imported ${imported.size} days"
    }

    fun exportBackup(uri: Uri, password: String) = io("Couldn't create backup") {
        val plain = CsvCodec.encode(logs.snapshot()).toByteArray()
        write(uri, BackupCrypto.encrypt(plain, password.toCharArray()))
        "Encrypted backup saved"
    }

    fun restoreBackup(uri: Uri, password: String) = io("Couldn't restore backup") {
        val plain = BackupCrypto.decrypt(read(uri), password.toCharArray())
            ?: return@io "Wrong password, or not a Cyclea backup"
        val imported = CsvCodec.decode(String(plain))
        logs.importLogs(imported)
        "Restored ${imported.size} days"
    }

    fun deleteAll() = io("Couldn't delete") {
        logs.deleteAll()
        "All data deleted"
    }

    private fun io(errorMessage: String, block: suspend () -> String) {
        viewModelScope.launch {
            val message = try {
                withContext(Dispatchers.IO) { block() }
            } catch (e: Exception) {
                errorMessage
            }
            _events.trySend(message)
        }
    }

    private fun read(uri: Uri): ByteArray =
        ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("cannot open")

    private fun write(uri: Uri, bytes: ByteArray) {
        ctx.contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes) } ?: error("cannot open")
    }
}
