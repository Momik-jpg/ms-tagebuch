package app.ruhepol.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.compose.material.icons.outlined.Insights
import app.ruhepol.R
import app.ruhepol.data.Entry
import app.ruhepol.data.Medication
import app.ruhepol.data.injectionsPlanned
import app.ruhepol.data.injectionsTaken
import app.ruhepol.data.plannedMeds
import app.ruhepol.data.uncoveredMeds
import app.ruhepol.ui.Routes
import app.ruhepol.ui.components.BurdenDot
import app.ruhepol.ui.components.SectionCard
import app.ruhepol.ui.components.Pill
import app.ruhepol.ui.components.PillFlow
import app.ruhepol.ui.theme.LocalBurden
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
fun CalendarScreen(entries: List<Entry>, meds: List<Medication>, showHeadache: Boolean, nav: NavController) {
    var yearView by rememberSaveable { mutableStateOf(false) }
    var month by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var year by rememberSaveable { mutableIntStateOf(LocalDate.now().year) }
    var headFilter by rememberSaveable { mutableStateOf(false) }
    val headOnly = headFilter && showHeadache
    // Filter "Nur Kopfweh": nur Tage mit Kopfschmerz/Migräne, Farbe = Stärke des Kopfwehs
    val byDay = remember(entries, headOnly) {
        entries.mapNotNull { e -> (if (headOnly) e.headacheLevel() else e.burden())?.let { e.date to it } }
            .groupBy({ it.first }, { it.second }).mapValues { (_, v) -> v.max() }
    }
    // Spritzen-Medikamente (z. B. 1× pro Monat): Tage mit eingetragener (true) oder erst geplanter (false) Spritze
    val hasShots = remember(meds) { meds.any { it.isInjection() && !it.isDaily() } }
    val shotDays = remember(entries, meds, month) {
        if (!hasShots) emptyMap() else {
            val ym = YearMonth.parse(month)
            val byDate = entries.groupBy { it.date }
            buildMap {
                (1..ym.lengthOfMonth()).map { ym.atDay(it) }.forEach { d ->
                    val day = byDate[d].orEmpty()
                    if (injectionsTaken(day, meds).isNotEmpty()) put(d, true)
                    else if (injectionsPlanned(d, day, meds, LocalDate.now()).isNotEmpty()) put(d, false)
                }
            }
        }
    }

    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.tab_calendar), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 12.dp))
        // Umbricht bei schmalen Handys oder grosser Schrift statt abzuschneiden
        PillFlow {
            Pill(stringResource(R.string.view_month), !yearView, { yearView = false })
            Pill(stringResource(R.string.view_year), yearView, { yearView = true })
            Pill(stringResource(R.string.tab_insights), false, { nav.navigate(Routes.INSIGHTS) }, leading = androidx.compose.material.icons.Icons.Outlined.Insights)
        }
        if (showHeadache) PillFlow {
            Pill(stringResource(R.string.filter_headache), headOnly, { headFilter = !headFilter }, leading = androidx.compose.material.icons.Icons.Rounded.FilterList)
        }
        if (yearView) YearView(year, { year = it }, byDay, headOnly) { d -> nav.navigate(Routes.day(d.toString())) }
        else MonthView(YearMonth.parse(month), { month = it.toString() }, byDay, shotDays) { d -> nav.navigate(Routes.day(d.toString())) }
        if (headOnly && !yearView) Text(
            stringResource(R.string.sum_headache_days, byDay.keys.count { YearMonth.from(it).toString() == month }),
            style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 4.dp),
        )
        Legend(headOnly, showShot = hasShots && !yearView)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun MonthView(ym: YearMonth, onChange: (YearMonth) -> Unit, byDay: Map<LocalDate, Int>, shotDays: Map<LocalDate, Boolean>, onDay: (LocalDate) -> Unit) {
    val burden = LocalBurden.current
    val locale = Locale.getDefault()
    val firstDow = WeekFields.of(locale).firstDayOfWeek
    val today = LocalDate.now()
    // Tablet: flachere Felder, damit der ganze Monat ohne Scrollen sichtbar ist
    val cellRatio = if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600) 1.5f else 1f
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton({ onChange(ym.minusMonths(1)) }) { Icon(Icons.Rounded.ChevronLeft, stringResource(R.string.previous)) }
            Text(
                ym.month.getDisplayName(TextStyle.FULL_STANDALONE, locale).replaceFirstChar { it.uppercase() } + " " + ym.year,
                style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
            )
            IconButton({ onChange(ym.plusMonths(1)) }, enabled = ym < YearMonth.now()) { Icon(Icons.Rounded.ChevronRight, stringResource(R.string.next)) }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            (0 until 7).forEach { i ->
                val dow = firstDow.plus(i.toLong())
                Text(dow.getDisplayName(TextStyle.SHORT, locale), Modifier.weight(1f), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(6.dp))
        val first = ym.atDay(1)
        val offset = ((first.dayOfWeek.value - firstDow.value) + 7) % 7
        val cells = offset + ym.lengthOfMonth()
        val rows = (cells + 6) / 7
        (0 until rows).forEach { r ->
            Row(Modifier.fillMaxWidth()) {
                (0 until 7).forEach { c ->
                    val idx = r * 7 + c - offset
                    Box(Modifier.weight(1f).aspectRatio(cellRatio).padding(3.dp), contentAlignment = Alignment.Center) {
                        if (idx in 0 until ym.lengthOfMonth()) {
                            val d = ym.atDay(idx + 1)
                            val level = byDay[d]
                            val future = d.isAfter(today)
                            Box(
                                Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                                    .background(if (level != null) burden.of(level) else Color.Transparent)
                                    .then(if (d == today) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)) else Modifier)
                                    .then(if (!future) Modifier.clickable { onDay(d) } else Modifier),
                                contentAlignment = Alignment.Center,
                            ) {
                                // Nicht nur Farbe: Punkte zeigen die Stärke auch bei Farbsehschwäche
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${idx + 1}", style = MaterialTheme.typography.bodySmall, maxLines = 1, softWrap = false,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (future) 0.38f else 1f))
                                    val marks = level != null && level > 0
                                    val shot = shotDays[d]
                                    if (marks || shot != null) Row(
                                        Modifier.padding(top = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        if (marks) BurdenMarks(level!!)
                                        if (shot != null) ShotMark(alpha = if (shot) 1f else 0.38f)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YearView(year: Int, onChange: (Int) -> Unit, byDay: Map<LocalDate, Int>, headOnly: Boolean, onDay: (LocalDate) -> Unit) {
    val burden = LocalBurden.current
    val locale = Locale.getDefault()
    val today = LocalDate.now()
    val inYear = byDay.filterKeys { it.year == year }
    val dayRatio = if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600) 1f else 0.62f
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton({ onChange(year - 1) }) { Icon(Icons.Rounded.ChevronLeft, stringResource(R.string.previous)) }
            Text("$year", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            IconButton({ onChange(year + 1) }, enabled = year < today.year) { Icon(Icons.Rounded.ChevronRight, stringResource(R.string.next)) }
        }
        Spacer(Modifier.height(8.dp))
        (1..12).forEach { m ->
            val ym = YearMonth.of(year, m)
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(ym.month.getDisplayName(TextStyle.SHORT_STANDALONE, locale).take(3), Modifier.width(34.dp), maxLines = 1, softWrap = false,
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    (1..31).forEach { d ->
                        Box(Modifier.weight(1f).aspectRatio(dayRatio)) {
                            if (d <= ym.lengthOfMonth()) {
                                val date = ym.atDay(d)
                                val level = byDay[date]
                                Box(
                                    Modifier.fillMaxSize().clip(RoundedCornerShape(3.dp))
                                        .background(if (date.isAfter(today)) burden.empty.copy(alpha = 0.4f) else burden.of(level))
                                        .then(if (!date.isAfter(today)) Modifier.clickable { onDay(date) } else Modifier)
                                        .semantics { contentDescription = date.toString() },
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        val counts = (0..3).map { l -> inYear.values.count { it == l } }
        Text(if (headOnly) stringResource(R.string.sum_headache_days, inYear.size) else stringResource(R.string.year_summary, inYear.size, counts[2] + counts[3]), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun burdenMarks(level: Int) = "•".repeat(level.coerceIn(1, 3))

/** Kleine gezeichnete Punkte (1–3); wachsen nicht mit der Schriftgrösse und passen in jede Zelle. */
@Composable
private fun BurdenMarks(level: Int) {
    val c = MaterialTheme.colorScheme.onSurface
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(level.coerceIn(1, 3)) { Box(Modifier.size(4.dp).clip(androidx.compose.foundation.shape.CircleShape).background(c)) }
    }
}

/** Spritzen-Symbol (gleiche Farbe wie die Punkte, feste Grösse): kräftig = eingetragen, blass = erst geplant. */
@Composable
private fun ShotMark(size: Int = 10, alpha: Float = 1f) {
    Icon(
        Icons.Rounded.Vaccines, stringResource(R.string.cal_injection),
        Modifier.size(size.dp), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
    )
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun Legend(headOnly: Boolean, showShot: Boolean) {
    val b = LocalBurden.current
    androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(b.none to R.string.legend_good, b.mild to R.string.int_mild, b.moderate to R.string.int_moderate, b.strong to R.string.int_strong).forEachIndexed { i, (c, l) ->
            if (headOnly && i == 0) return@forEachIndexed
            Row(verticalAlignment = Alignment.CenterVertically) {
                BurdenDot(c, 12); Spacer(Modifier.width(6.dp))
                Text(stringResource(l) + (if (i > 0) " " + burdenMarks(i) else ""), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (showShot) Row(verticalAlignment = Alignment.CenterVertically) {
            ShotMark(size = 12); Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.cal_injection), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayScreen(date: String, entries: List<Entry>, meds: List<Medication>, nav: NavController) {
    val d = LocalDate.parse(date)
    val list = entries.filter { it.date == d }.sortedBy { it.dateTime }
    // Medikamente ohne Startdatum nicht für Tage vor dem ersten Eintrag behaupten
    val firstDay = entries.minOfOrNull { it.date } ?: LocalDate.now()
    val dueMeds = uncoveredMeds(list, meds, d).filter { it.startDate() != null || !d.isBefore(firstDay) }
    val planned = if (d.isBefore(LocalDate.now())) emptyList() else plannedMeds(list, meds, d)
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(d.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL))) },
                navigationIcon = { IconButton({ nav.popBackStack() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { nav.navigate(Routes.entry(date = date)) },
                icon = { Icon(Icons.Rounded.Add, null) }, text = { Text(stringResource(R.string.add_entry)) },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
            )
        },
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (list.isEmpty()) Text(stringResource(R.string.day_empty), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (dueMeds.isNotEmpty()) SectionCard(title = stringResource(R.string.day_meds), subtitle = stringResource(R.string.day_meds_sub)) {
                dueMeds.forEach { m -> Text(m.label(), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 3.dp)) }
            }
            if (planned.isNotEmpty()) SectionCard {
                Text(stringResource(R.string.meds_planned, planned.joinToString(", ") { it.label() }), style = MaterialTheme.typography.bodyLarge)
            }
            list.forEach { e -> EntryCard(e) { nav.navigate(Routes.entry(id = e.id)) } }
            Spacer(Modifier.size(80.dp))
        }
    }
}
