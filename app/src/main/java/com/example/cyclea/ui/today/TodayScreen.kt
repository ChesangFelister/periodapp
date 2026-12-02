package com.example.cyclea.ui.today

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cyclea.domain.model.Confidence
import com.example.cyclea.domain.model.Prediction
import com.example.cyclea.ui.components.SoftCard
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodayScreen(onLog: (LocalDate) -> Unit, vm: TodayViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    var showSeed by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Text(
            s.today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        CycleRing(s)

        if (!s.hasCycles) {
            SoftCard(title = "Let's get started") {
                Text(
                    "Add the start of your last period and I'll make a first estimate right away. " +
                        "It gets more accurate with every cycle you log.",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Button(onClick = { showSeed = true }) { Text("Add my last period") }
            }
        } else {
            SoftCard(title = "Your next period") {
                Text(predictionText(s), style = MaterialTheme.typography.bodyLarge)
                s.prediction?.let {
                    Text(
                        confidenceText(it),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Button(onClick = { onLog(s.today) }) {
            Text(if (s.loggedToday) "Edit today's log" else "Log today")
        }
        if (!s.onPeriod) {
            FilledTonalButton(onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                vm.startPeriodToday()
            }) { Text("My period started today") }
        }
    }

    if (showSeed) {
        SeedPeriodDialog(
            onDismiss = { showSeed = false },
            onConfirm = { date, length ->
                vm.seedLastPeriod(date, length)
                showSeed = false
            },
        )
    }
}

@Composable
private fun CycleRing(s: TodayState) {
    val track = MaterialTheme.colorScheme.secondaryContainer
    val progressColor = MaterialTheme.colorScheme.primary
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.75f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3_000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulseAlpha",
    )
    val progress = s.cycleDay?.let { (it.toFloat() / s.expectedLength).coerceIn(0.03f, 1f) } ?: 0f

    Box(Modifier.size(248.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 22.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)
            drawArc(track, -90f, 360f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            if (progress > 0f) {
                drawArc(
                    progressColor.copy(alpha = pulse), -90f, 360f * progress, false, topLeft, arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (s.cycleDay == null) {
                Text("Welcome", style = MaterialTheme.typography.headlineMedium)
                Text("Log your first period", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text("Day ${s.cycleDay}", style = MaterialTheme.typography.headlineLarge)
                Text(
                    if (s.onPeriod) "Period" else "of your cycle",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private val dayFmt: DateTimeFormatter get() = DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())

private fun predictionText(s: TodayState): String {
    val p = s.prediction ?: return "Log your first period and I'll start learning your rhythm."
    return when {
        s.today.isBefore(p.earliest) ->
            "Your period may start between ${p.earliest.format(dayFmt)} and ${p.latest.format(dayFmt)}."
        s.today in p -> "Your period may start any day now."
        else -> "Your period seems a little late. That's okay, cycles vary."
    }
}

private fun confidenceText(p: Prediction): String {
    val label = when (p.confidence) {
        Confidence.LOW -> "Still learning your pattern"
        Confidence.MEDIUM -> "Fairly steady pattern"
        Confidence.HIGH -> "Very regular pattern"
    }
    return "$label · based on ${p.basedOnCycles} cycle${if (p.basedOnCycles == 1) "" else "s"}"
}
