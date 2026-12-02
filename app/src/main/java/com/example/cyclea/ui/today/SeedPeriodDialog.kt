package com.example.cyclea.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.cyclea.ui.components.SoftChip
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Asks for the first day of the last period and roughly how many days it lasted. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeedPeriodDialog(onDismiss: () -> Unit, onConfirm: (LocalDate, Int) -> Unit) {
    val pastOnly = remember {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= System.currentTimeMillis()
        }
    }
    val pickerState = rememberDatePickerState(selectableDates = pastOnly)
    var length by remember { mutableIntStateOf(5) }

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = pickerState.selectedDateMillis != null,
                onClick = {
                    pickerState.selectedDateMillis?.let { ms ->
                        val date = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                        onConfirm(date, length)
                    }
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            DatePicker(state = pickerState, showModeToggle = false, title = {
                Text("First day of your last period", Modifier.padding(start = 24.dp, top = 16.dp), style = MaterialTheme.typography.titleMedium)
            })
            Text("About how many days did it last?", Modifier.padding(horizontal = 24.dp), style = MaterialTheme.typography.bodyMedium)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                (3..7).forEach { n -> SoftChip(selected = length == n, label = "$n", onClick = { length = n }) }
            }
        }
    }
}
