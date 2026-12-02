package com.example.cyclea.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cyclea.domain.model.DayLog
import com.example.cyclea.domain.model.FlowLevel
import com.example.cyclea.ui.components.SoftCard
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(onDay: (LocalDate) -> Unit, vm: CalendarViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val locale = Locale.getDefault()
    val firstDow = WeekFields.of(locale).firstDayOfWeek
    val first = s.month.atDay(1)
    val offset = (first.dayOfWeek.value - firstDow.value + 7) % 7
    val rows = (offset + s.month.lengthOfMonth() + 6) / 7

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = vm::previous) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous month") }
            Text(
                s.month.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale)),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = vm::next) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next month") }
        }

        SoftCard {
            Row(Modifier.fillMaxWidth()) {
                for (i in 0 until 7) {
                    val dow: DayOfWeek = firstDow.plus(i.toLong())
                    Text(
                        dow.getDisplayName(TextStyle.NARROW, locale),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            for (r in 0 until rows) {
                Row(Modifier.fillMaxWidth()) {
                    for (c in 0 until 7) {
                        val dayNumber = r * 7 + c - offset + 1
                        if (dayNumber < 1 || dayNumber > s.month.lengthOfMonth()) {
                            Box(Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val date = s.month.atDay(dayNumber)
                            DayCell(
                                date = date,
                                log = s.logs[date],
                                inWindow = s.prediction?.contains(date) == true,
                                predictedPeriod = date in s.predictedPeriodDays,
                                isToday = date == s.today,
                                onClick = { onDay(date) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Legend(MaterialTheme.colorScheme.primary, "Period")
            Legend(MaterialTheme.colorScheme.primaryContainer, "Spotting")
            Legend(MaterialTheme.colorScheme.secondaryContainer, "Window")
            Legend(Color.Transparent, "Expected period", outlined = true)
        }
        TextButton(onClick = vm::thisMonth) { Text("Jump to this month") }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    log: DayLog?,
    inWindow: Boolean,
    predictedPeriod: Boolean,
    isToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val isPeriod = (log?.flow ?: 0) >= FlowLevel.PERIOD_MIN
    val bg = when {
        isPeriod -> cs.primary
        log?.flow == FlowLevel.SPOTTING -> cs.primaryContainer
        inWindow -> cs.secondaryContainer
        else -> Color.Transparent
    }
    val fg = if (isPeriod) cs.onPrimary else cs.onSurface

    Box(
        modifier
            .padding(3.dp)
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(bg)
            .then(
                when {
                    isToday -> Modifier.border(2.dp, cs.tertiary, CircleShape)
                    predictedPeriod && !isPeriod -> Modifier.border(1.5.dp, cs.primary.copy(alpha = 0.8f), CircleShape)
                    else -> Modifier
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(date.dayOfMonth.toString(), color = fg, style = MaterialTheme.typography.bodyMedium)
        if (log != null) {
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp).size(4.dp).background(fg, CircleShape))
        }
    }
}

@Composable
private fun Legend(color: Color, label: String, outlined: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier.size(14.dp).background(color, CircleShape).then(
                if (outlined) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier
            )
        )
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
