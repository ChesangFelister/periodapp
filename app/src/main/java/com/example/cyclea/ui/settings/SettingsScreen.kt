package com.example.cyclea.ui.settings

import android.Manifest
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cyclea.system.AppLock
import com.example.cyclea.ui.components.SoftCard

private enum class PasswordMode { BACKUP, RESTORE }

@Composable
fun SettingsScreen(vm: SettingsViewModel = hiltViewModel()) {
    val ctx = LocalContext.current
    val s by vm.settings.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        vm.events.collect { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() }
    }

    // --- file pickers (Storage Access Framework: the user chooses where files go) ---
    val exportCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let(vm::exportCsv)
    }
    val importCsv = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(vm::importCsv)
    }
    var backupPassword by remember { mutableStateOf<String?>(null) }
    val createBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val pw = backupPassword
        backupPassword = null
        if (uri != null && pw != null) vm.exportBackup(uri, pw)
    }
    var restoreUri by remember { mutableStateOf<Uri?>(null) }
    var passwordMode by remember { mutableStateOf<PasswordMode?>(null) }
    val pickBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            restoreUri = uri
            passwordMode = PasswordMode.RESTORE
        }
    }
    var confirmDelete by remember { mutableStateOf(false) }

    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)

        SoftCard(title = "Privacy") {
            ToggleRow("App lock", "Fingerprint, face, or your phone's PIN", s.lockEnabled) { on ->
                if (on && !AppLock.isAvailable(ctx)) {
                    Toast.makeText(ctx, "Set up a screen lock on your phone first", Toast.LENGTH_LONG).show()
                } else vm.setLock(on)
            }
            ToggleRow("Hide in screenshots & recents", "Blocks screenshots and blurs the app switcher", s.secureScreen, vm::setSecureScreen)
            ToggleRow("Discreet notifications", "Shows \"A gentle reminder\" instead of details", s.discreetNotifications, vm::setDiscreet)
        }

        SoftCard(title = "Reminders") {
            ToggleRow("Period reminders", "A heads-up before, and a kind nudge if it's late", s.periodReminders) {
                if (it) askNotificationPermission()
                vm.setPeriodReminders(it)
            }
            ToggleRow("Daily check-in", "A small evening reminder to log", s.dailyNudge) {
                if (it) askNotificationPermission()
                vm.setDailyNudge(it)
            }
        }

        SoftCard(title = "Your data") {
            Text(
                "Everything stays on this device, encrypted. Nothing is uploaded or backed up to the cloud.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ActionRow("Export as CSV") { exportCsv.launch("cyclea-export.csv") }
            ActionRow("Import from CSV") { importCsv.launch(arrayOf("text/*", "application/*")) }
            ActionRow("Create encrypted backup") { passwordMode = PasswordMode.BACKUP }
            ActionRow("Restore encrypted backup") { pickBackup.launch(arrayOf("*/*")) }
            ActionRow("Delete all data") { confirmDelete = true }
        }
    }

    passwordMode?.let { mode ->
        PasswordDialog(
            title = if (mode == PasswordMode.BACKUP) "Choose a backup password" else "Enter backup password",
            hint = if (mode == PasswordMode.BACKUP) "If you forget it, the backup can't be opened." else null,
            onDismiss = { passwordMode = null; restoreUri = null },
            onConfirm = { pw ->
                if (mode == PasswordMode.BACKUP) {
                    backupPassword = pw
                    createBackup.launch("cyclea-backup.ptb")
                } else {
                    restoreUri?.let { vm.restoreBackup(it, pw) }
                }
                passwordMode = null
                restoreUri = null
            },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete all data?") },
            text = { Text("This removes every log from this device and can't be undone. Consider exporting a backup first.") },
            confirmButton = { TextButton(onClick = { vm.deleteAll(); confirmDelete = false }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Keep my data") } },
            shape = MaterialTheme.shapes.large,
        )
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ActionRow(label: String, onClick: () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
    )
}

@Composable
private fun PasswordDialog(title: String, hint: String?, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var pw by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pw, onValueChange = { pw = it }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    placeholder = { Text("Password") },
                )
                if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(pw) }, enabled = pw.length >= 6) { Text("Continue") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        shape = MaterialTheme.shapes.large,
    )
}
