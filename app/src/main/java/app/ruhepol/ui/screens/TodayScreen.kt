package app.ruhepol.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.foundation.border
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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

    val catStyle = app.ruhepol.ui.theme.LocalCatStyle.current
    LazyColumn(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            val cat = app.ruhepol.ui.theme.LocalCatStyle.current
            Row(Modifier.padding(top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (cat) {
                    // Jeden Tag ein anderes Foto der Katze
                    val photos = app.ruhepol.ui.theme.CatPhotos.faces
                    androidx.compose.foundation.Image(
                        androidx.compose.ui.res.painterResource(photos[today.dayOfYear % photos.size]), null,
                        Modifier.size(72.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .border(3.dp, MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    )
                    Spacer(Modifier.width(16.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(dateText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text(greeting, style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                }
            }
        }
        // Ein grosser Knopf: Eintrag machen (antippen)
        item {
            Surface(
                onClick = { nav.navigate(Routes.entry()) },
                shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                        Icon(if (app.ruhepol.ui.theme.LocalCatStyle.current) Icons.Rounded.Pets else Icons.Rounded.EditNote, null, Modifier.size(34.dp))
                    }
                    Spacer(Modifier.width(18.dp))
                    Column {
                        Text(stringResource(R.string.today_add), style = MaterialTheme.typography.titleLarge)
                        Text(stringResource(R.string.today_add_sub), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SmallAction(Modifier.weight(1f), Icons.Rounded.Mic, stringResource(R.string.voice_small)) { nav.navigate(Routes.entry(voice = true)) }
                if (settings.showHeadache) SmallAction(Modifier.weight(1f), Icons.Rounded.Bolt, stringResource(R.string.action_attack_short)) { nav.navigate(Routes.entry(head = true)) }
            }
        }
        item { WeekStrip(entries, nav) }
        // Katzen-Stil: jeden Tag ein anderes Foto, antippen zeigt das nächste
        if (catStyle) item {
            val cards = app.ruhepol.ui.theme.CatPhotos.cards
            var idx by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableIntStateOf(today.dayOfYear % cards.size) }
            Surface(
                onClick = { idx = (idx + 1) % cards.size },
                shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    androidx.compose.foundation.Image(
                        androidx.compose.ui.res.painterResource(cards[idx]), stringResource(R.string.cat_photo_desc),
                        // Auf Tablets nicht riesig: höchstens 240 dp hoch, Bild wird zugeschnitten
                        Modifier.fillMaxWidth().height(minOf((androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.coerceAtMost(720) - 40).dp * 0.75f, 240.dp)),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    )
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Pets, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.cat_moment), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
            }
        }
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
private fun SmallAction(modifier: Modifier, icon: ImageVector, title: String, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier.heightIn(min = 64.dp), shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh, contentColor = MaterialTheme.colorScheme.onSurface) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Text(title, style = MaterialTheme.typography.titleSmall)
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
        // Jede Spalte teilt sich die Breite: kein Überlauf auf schmalen Handys
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            (6 downTo 0).forEach { back ->
                val d = today.minusDays(back.toLong())
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { nav.navigate(Routes.day(d.toString())) }.padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(d.dayOfWeek.getDisplayName(TextStyle.NARROW, locale), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.widthIn(max = 36.dp).fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(10.dp)).background(burden.of(byDay[d])), contentAlignment = Alignment.Center) {
                        Text(d.dayOfMonth.toString(), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 1, softWrap = false,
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
    Surface(onClick = onClick, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, contentColor = MaterialTheme.colorScheme.onSurface, modifier = Modifier.fillMaxWidth()) {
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
