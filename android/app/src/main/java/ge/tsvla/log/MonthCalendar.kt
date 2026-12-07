package ge.tsvla.log

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle

internal fun monthWeeks(month: YearMonth): List<List<LocalDate?>> {
    val blanks = month.atDay(1).dayOfWeek.value - 1
    val days: List<LocalDate?> = List(blanks) { null } + (1..month.lengthOfMonth()).map(month::atDay)
    val padding = (7 - days.size % 7) % 7
    return (days + List(padding) { null }).chunked(7)
}

@Composable
internal fun MonthCalendar(month: YearMonth, selectedDate: LocalDate, currentDate: LocalDate,
                           counts: Map<String, Int>, onStep: (Long) -> Unit, onSelect: (LocalDate) -> Unit) {
    val locale = supportedUiLocale(LocalConfiguration.current.locales[0])
    val monthLabel = month.atDay(1).format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    val fullDate = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale) }
    val weeks = remember(month) { monthWeeks(month) }
    val c = MaterialTheme.colorScheme
    val arrowShape = RoundedCornerShape(12.dp)
    OutlinedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = c.surface)) {
        Column(Modifier.padding(horizontal=10.dp,vertical=8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.SpaceBetween) {
                val prev = stringResource(R.string.prev)
                val next = stringResource(R.string.next)
                Text(monthLabel,Modifier.weight(1f).padding(start=8.dp),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
                Box(Modifier.size(48.dp).clip(arrowShape).semantics { contentDescription = prev }
                    .clickable(role=Role.Button) { onStep(-1) }, contentAlignment=Alignment.Center) {
                    Text("‹",style=MaterialTheme.typography.headlineMedium,color=c.primary)
                }
                Box(Modifier.size(48.dp).clip(arrowShape).semantics { contentDescription = next }
                    .clickable(role=Role.Button) { onStep(1) }, contentAlignment=Alignment.Center) {
                    Text("›",style=MaterialTheme.typography.headlineMedium,color=c.primary)
                }
            }
            Row(Modifier.fillMaxWidth()) {
                DayOfWeek.entries.forEach { weekday ->
                    Box(Modifier.weight(1f).height(27.dp),contentAlignment=Alignment.Center) {
                        Text(weekday.getDisplayName(TextStyle.SHORT_STANDALONE,locale),style=MaterialTheme.typography.labelSmall,maxLines=1,color=c.onSurfaceVariant)
                    }
                }
            }
            HorizontalDivider(color = c.outlineVariant)
            weeks.forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    week.forEach { date ->
                        if (date==null) Spacer(Modifier.weight(1f).height(43.dp))
                        else {
                            val active = date == selectedDate
                            val isToday = date == currentDate
                            val count = counts[date.toString()] ?: 0
                            val spoken = fullDate.format(date) + if(count>0) ", " + stringResource(R.string.calendar_has_shift) else ""
                            var shape: Modifier = Modifier
                            if (active) shape=shape.background(c.primary,arrowShape)
                            else if (isToday) shape=shape.border(1.dp,c.primary,arrowShape)
                            Column(
                                Modifier.weight(1f).height(43.dp).padding(2.dp).clip(arrowShape).then(shape)
                                    .testTag("day-" + date).semantics { contentDescription=spoken; selected=active }
                                    .clickable(role=Role.Button) { onSelect(date) },
                                horizontalAlignment=Alignment.CenterHorizontally,
                                verticalArrangement=Arrangement.Center
                            ) {
                                Text(date.dayOfMonth.toString(), style=MaterialTheme.typography.bodyMedium,
                                    fontWeight=if(active || count>0) FontWeight.SemiBold else FontWeight.Normal,
                                    color=if(active)c.onPrimary else c.onSurface)
                                Box(Modifier.size(5.dp).then(if(count>0)Modifier.background(if(active)c.onPrimary else c.primary,CircleShape) else Modifier))
                            }
                        }
                    }
                }
            }
        }
    }
}

