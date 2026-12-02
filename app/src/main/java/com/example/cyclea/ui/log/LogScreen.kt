package com.example.cyclea.ui.log

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cyclea.domain.model.FlowLevel
import com.example.cyclea.ui.components.SoftCard
import com.example.cyclea.ui.components.SoftChip
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val MOODS = listOf("😣", "🙁", "😐", "🙂", "😊")
private val ENERGY = listOf("1", "2", "3", "4", "5")
private val MOOD_LABELS = listOf("Very low", "Low", "Neutral", "Good", "Great")
private val ENERGY_LABELS = listOf("Energy very low", "Energy low", "Energy medium", "Energy high", "Energy very high")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogScreen(onBack: () -> Unit, vm: LogViewModel = hiltViewModel()) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val day = ui.day
    var showAdd by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text(
                if (vm.date == LocalDate.now()) "Today"
                else vm.date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())),
                style = MaterialTheme.typography.headlineMedium,
            )
        }

        SoftCard(title = "Flow") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowLevel.labels.forEachIndexed { level, label ->
                    SoftChip(selected = day.flow == level, label = label, onClick = { vm.setFlow(level) })
                }
            }
        }

        SoftCard(title = "Mood") {
            RatingRow(MOODS, MOOD_LABELS, day.mood, vm::setMood)
        }

        SoftCard(title = "Energy") {
            RatingRow(ENERGY, ENERGY_LABELS, day.energy, vm::setEnergy)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Low", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("High", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        SoftCard(title = "Symptoms") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ui.symptoms.forEach { name ->
                    SoftChip(selected = name in day.symptoms, label = name, onClick = { vm.toggleSymptom(name) })
                }
                SoftChip(selected = false, label = "+ Add", onClick = { showAdd = true })
            }
        }

        SoftCard(title = "Notes") {
            OutlinedTextField(
                value = day.notes,
                onValueChange = vm::setNotes,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Anything you'd like to remember") },
                minLines = 3,
                shape = MaterialTheme.shapes.medium,
            )
        }

        Button(onClick = onBack, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Done") }
        if (!day.isEmpty) {
            TextButton(onClick = vm::clearDay, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Clear this day")
            }
        }
        Text(
            "Changes are saved automatically.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }

    if (showAdd) AddSymptomDialog(onDismiss = { showAdd = false }, onAdd = { vm.addSymptom(it); showAdd = false })
}

/** Tap to select 1..5; tap the selected one again to clear it. */
@Composable
private fun RatingRow(items: List<String>, labels: List<String>, selected: Int?, onSelect: (Int?) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        items.forEachIndexed { i, label ->
            val value = i + 1
            val isSelected = selected == value
            Box(
                Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .semantics {
                        contentDescription = labels[i]
                        role = Role.Button
                        this.selected = isSelected
                    }
                    .clickable { onSelect(if (isSelected) null else value) },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

@Composable
private fun AddSymptomDialog(onDismiss: () -> Unit, onAdd: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add a symptom") },
        text = {
            OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, placeholder = { Text("e.g. Dizziness") })
        },
        confirmButton = { TextButton(onClick = { onAdd(text) }, enabled = text.isNotBlank()) { Text("Add") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        shape = MaterialTheme.shapes.large,
    )
}
