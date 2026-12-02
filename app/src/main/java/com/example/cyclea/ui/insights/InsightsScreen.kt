package com.example.cyclea.ui.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cyclea.domain.Regularity
import com.example.cyclea.ui.components.SoftCard

@Composable
fun InsightsScreen(vm: InsightsViewModel = hiltViewModel()) {
    val insights by vm.insights.collectAsStateWithLifecycle()
    val i = insights ?: return

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Insights", style = MaterialTheme.typography.headlineMedium)

        if (i.cyclesTracked < 2) {
            SoftCard {
                Text(
                    "Patterns appear after you've logged two periods. For now, just log whenever it feels easy.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Stat("Avg cycle", i.avgCycle?.let { "%.0f days".format(it) } ?: "–", Modifier.weight(1f))
            Stat("Avg period", i.avgPeriod?.let { "%.1f days".format(it) } ?: "–", Modifier.weight(1f))
        }
        Stat(
            "Regularity",
            when (i.regularity) {
                Regularity.UNKNOWN -> "Still learning"
                Regularity.VERY_REGULAR -> "Very regular"
                Regularity.REGULAR -> "Fairly regular"
                Regularity.VARIABLE -> "Varies from cycle to cycle"
            },
            Modifier.fillMaxWidth(),
        )

        if (i.cycleHistory.isNotEmpty()) {
            SoftCard(title = "Cycle length (days)") { CycleBars(i.cycleHistory) }
        }

        if (i.topSymptoms.isNotEmpty()) {
            SoftCard(title = "Most logged symptoms") {
                val max = i.topSymptoms.maxOf { it.count }.toFloat()
                i.topSymptoms.forEach { stat ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stat.name, style = MaterialTheme.typography.bodyMedium)
                            Text("${stat.count}×", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Box(
                            Modifier.fillMaxWidth(stat.count / max).height(8.dp)
                                .clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.secondary)
                        )
                        if (stat.count >= 3 && stat.typicalCycleDay != null) {
                            Text(
                                "Usually around day ${stat.typicalCycleDay} of your cycle",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        SoftCard(title = "How this works") {
            Text(
                "Predictions come only from your own logged periods. Recent cycles count more, " +
                    "and unusually short or long ones (under 15 or over 60 days) are ignored. " +
                    "The window shows how much your cycles usually vary: steady cycles give a narrow " +
                    "window, varied cycles a wider one. These are estimates, not medical advice, " +
                    "and they can't be used as contraception.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    SoftCard(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun CycleBars(lengths: List<Int>) {
    val max = lengths.max().toFloat()
    Row(
        Modifier.fillMaxWidth().height(140.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        lengths.forEachIndexed { index, len ->
            val isLast = index == lengths.lastIndex
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                Text("$len", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box(
                    Modifier.fillMaxWidth(0.7f).height(96.dp * (len / max))
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                        .background(if (isLast) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary)
                )
            }
        }
    }
}
