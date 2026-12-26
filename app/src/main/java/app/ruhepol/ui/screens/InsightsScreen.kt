package app.ruhepol.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import app.ruhepol.R
import app.ruhepol.data.Catalog
import app.ruhepol.data.Entry
import app.ruhepol.export.Exporter
import app.ruhepol.ui.components.SectionCard
import java.time.LocalDate

/**
 * Bewusst schlicht: Übersicht über das Erfasste, keine Interpretation oder Diagnose.
 */
@Composable
fun InsightsScreen(entries: List<Entry>, showHeadache: Boolean, onBack: (() -> Unit)? = null, onEntry: (Entry) -> Unit = {}) {
    val ctx = LocalContext.current
    var range by rememberSaveable { mutableIntStateOf(1) }
    val days = listOf(30, 90, 365)[range]
    val from = LocalDate.now().minusDays(days.toLong() - 1)
    var headFilter by rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    val headOnly = headFilter && showHeadache
    val list = remember(entries, days, headOnly) { entries.filter { !it.date.isBefore(from) && (!headOnly || it.headacheLevel() != null) } }
    val ex = remember { Exporter(ctx) }

    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        androidx.compose.foundation.layout.Row(Modifier.padding(top = 12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            if (onBack != null) androidx.compose.material3.IconButton(onClick = onBack) {
                androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
            }
            Text(stringResource(R.string.tab_insights), style = MaterialTheme.typography.headlineMedium, maxLines = 2)
        }
        app.ruhepol.ui.components.PillFlow {
            listOf(R.string.range_30, R.string.range_90, R.string.range_365).forEachIndexed { i, l ->
                app.ruhepol.ui.components.Pill(stringResource(l), range == i, { range = i })
            }
            if (showHeadache) app.ruhepol.ui.components.Pill(stringResource(R.string.filter_headache), headOnly, { headFilter = !headFilter })
        }
        if (list.isEmpty()) {
            SectionCard { Text(stringResource(if (headOnly) R.string.filter_headache_none else R.string.insights_empty), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            return@Column
        }
        SectionCard(title = stringResource(R.string.insights_overview)) {
            ex.summaryLines(list).forEach { Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 3.dp)) }
        }
        SectionCard(title = stringResource(R.string.insights_wellbeing), subtitle = stringResource(R.string.insights_wellbeing_sub)) {
            WellbeingChart(list, from, days)
        }
        val top = list.flatMap { it.symptoms }.groupingBy { it.key }.eachCount().entries.sortedByDescending { it.value }.take(8)
        if (top.isNotEmpty()) SectionCard(title = stringResource(R.string.insights_symptoms)) {
            val max = top.first().value
            top.forEach { (k, v) -> Bar(Catalog.symptomByKey[k]?.let { stringResource(it.label) } ?: k, v, max, MaterialTheme.colorScheme.primary) }
        }
        val trig = list.flatMap { it.triggers }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(8)
        if (trig.isNotEmpty()) SectionCard(title = stringResource(R.string.insights_triggers)) {
            val max = trig.first().value
            trig.forEach { (k, v) -> Bar(Catalog.triggerByKey[k]?.let { stringResource(it.label) } ?: k, v, max, MaterialTheme.colorScheme.secondary) }
        }
        // Kopfweh-Tagebuch: jeder Eintrag mit Kopfweh, neuster zuerst
        if (headOnly) {
            val fmt = remember { java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.FULL) }
            list.sortedByDescending { it.dateTime }.groupBy { it.date }.forEach { (d, day) ->
                Text(d.format(fmt), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
                day.forEach { e -> EntryCard(e) { onEntry(e) } }
            }
        }
        Text(stringResource(R.string.insights_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun Bar(label: String, value: Int, max: Int, color: androidx.compose.ui.graphics.Color) {
    Column(Modifier.padding(vertical = 5.dp)) {
        Row {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text("$value×", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
            Box(Modifier.fillMaxWidth(value.toFloat() / max).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(color.copy(alpha = 0.7f)))
        }
    }
}

@Composable
private fun WellbeingChart(list: List<Entry>, from: LocalDate, days: Int) {
    val line = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant
    // Tageswerte; bei 365 Tagen Wochenmittel für eine ruhige Kurve
    val bucket = if (days > 90) 7 else 1
    val points = remember(list, days) {
        val byDay = list.filter { it.wellbeing > 0 }.groupBy { it.date }.mapValues { (_, v) -> v.map { it.wellbeing }.average() }
        (0 until days step bucket).mapNotNull { off ->
            val vals = (0 until bucket).mapNotNull { byDay[from.plusDays((off + it).toLong())] }
            if (vals.isEmpty()) null else off to vals.average()
        }
    }
    if (points.size < 2) {
        Text(stringResource(R.string.insights_need_more), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.height(140.dp), verticalArrangement = Arrangement.SpaceBetween) {
            listOf("5", "3", "1").forEach { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Spacer(Modifier.width(8.dp))
        Canvas(Modifier.weight(1f).height(140.dp)) {
            listOf(1.0, 3.0, 5.0).forEach { v ->
                val y = size.height - ((v - 1) / 4.0 * size.height).toFloat()
                drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }
            val path = Path()
            points.forEachIndexed { i, (off, v) ->
                val x = off.toFloat() / (days - 1).coerceAtLeast(1) * size.width
                val y = size.height - ((v - 1) / 4.0 * size.height).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, line, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            points.forEach { (off, v) ->
                val x = off.toFloat() / (days - 1).coerceAtLeast(1) * size.width
                val y = size.height - ((v - 1) / 4.0 * size.height).toFloat()
                drawCircle(line, radius = 3.dp.toPx(), center = Offset(x, y))
            }
        }
    }
}
