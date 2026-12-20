package app.ruhepol.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import app.ruhepol.R
import app.ruhepol.data.AppSettings
import app.ruhepol.data.Entry
import app.ruhepol.ui.Routes
import app.ruhepol.ui.components.MoodSelector
import app.ruhepol.ui.components.SectionCard
import app.ruhepol.ui.theme.LocalBurden
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun TodayScreen(entries: List<Entry>, settings: AppSettings, nav: NavController) {
    val today = LocalDate.now()
    val todays = entries.filter { it.date == today }.sortedByDescending { it.dateTime }
    val hour = LocalTime.now().hour
    val greeting = stringResource(when { hour < 5 -> R.string.greet_night; hour < 11 -> R.string.greet_morning; hour < 17 -> R.string.greet_day; hour < 22 -> R.string.greet_evening; else -> R.string.greet_night })
    val dateText = remember(today) { today.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)) }

    LazyColumn(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(Modifier.padding(top = 12.dp, bottom = 4.dp)) {
                Text(dateText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(greeting, style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
            }
        }
        item {
            SectionCard(title = stringResource(R.string.today_question)) {
                MoodSelector(0, onChange = { v -> nav.navigate(Routes.entry(mood = v)) })
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BigAction(Modifier.weight(1f), Icons.Rounded.Mic, stringResource(R.string.action_speak), stringResource(R.string.action_speak_sub),
                    MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer) { nav.navigate(Routes.entry(voice = true)) }
                BigAction(Modifier.weight(1f), Icons.Rounded.EditNote, stringResource(R.string.action_write), stringResource(R.string.action_write_sub),
                    MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer) { nav.navigate(Routes.entry()) }
            }
        }
        if (settings.showHeadache) item {
            Surface(
                onClick = { nav.navigate(Routes.entry(head = true)) },
                shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Bolt, null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(stringResource(R.string.action_attack), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        Text(stringResource(R.string.action_attack_sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f))
                    }
                }
            }
        }
        item { WeekStrip(entries, nav) }
        item {
            Text(
                if (todays.isEmpty()) stringResource(R.string.today_empty) else stringResource(R.string.today_entries),
                style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp),
            )
        }
        items(todays, key = { it.id }) { e -> EntryCard(e) { nav.navigate(Routes.entry(id = e.id)) } }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun BigAction(modifier: Modifier, icon: ImageVector, title: String, sub: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier.heightIn(min = 132.dp), shape = MaterialTheme.shapes.large, color = bg) {
        Column(Modifier.padding(20.dp)) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(fg.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = fg)
            }
            Spacer(Modifier.height(14.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = fg)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.75f))
        }
    }
}

@Composable
private fun WeekStrip(entries: List<Entry>, nav: NavController) {
    val burden = LocalBurden.current
    val today = LocalDate.now()
    val byDay = remember(entries) { entries.groupBy { it.date }.mapValues { (_, v) -> v.maxOf { it.burden() } } }
    val locale = Locale.getDefault()
    SectionCard(title = stringResource(R.string.last_7_days)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            (6 downTo 0).forEach { back ->
                val d = today.minusDays(back.toLong())
                Column(
                    Modifier.clip(RoundedCornerShape(12.dp)).clickable { nav.navigate(Routes.day(d.toString())) }.padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(d.dayOfWeek.getDisplayName(TextStyle.NARROW, locale), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(burden.of(byDay[d])), contentAlignment = Alignment.Center) {
                        Text(d.dayOfMonth.toString(), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (d == today) 1f else 0.7f))
                    }
                }
            }
        }
    }
}

@Composable
fun EntryCard(e: Entry, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val burden = LocalBurden.current
    val ex = remember { app.ruhepol.export.Exporter(ctx) }
    Surface(onClick = onClick, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(18.dp)) {
            Box(Modifier.padding(top = 4.dp).size(12.dp).clip(RoundedCornerShape(6.dp)).background(burden.of(e.burden())))
            Spacer(Modifier.width(14.dp))
            Column {
                Text(e.dateTime.format(DateTimeFormatter.ofPattern("HH:mm")), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                val lines = ex.entryLines(e)
                if (lines.isEmpty()) Text(stringResource(R.string.entry_no_details), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                lines.take(4).forEach { Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 2) }
            }
        }
    }
}
