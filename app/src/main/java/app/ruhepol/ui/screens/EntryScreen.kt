package app.ruhepol.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import app.ruhepol.R
import app.ruhepol.data.AppSettings
import app.ruhepol.data.Catalog
import app.ruhepol.data.Entry
import app.ruhepol.data.Headache
import app.ruhepol.data.Medication
import app.ruhepol.data.Side
import app.ruhepol.data.SymptomCategory
import app.ruhepol.data.SymptomEntry
import app.ruhepol.data.notIn
import app.ruhepol.data.plannedLabels
import app.ruhepol.data.plannedMeds
import app.ruhepol.ui.AppViewModel
import app.ruhepol.ui.components.LevelSegments
import app.ruhepol.ui.components.MoodSelector
import app.ruhepol.ui.components.Pill
import app.ruhepol.ui.components.PillFlow
import app.ruhepol.ui.components.SectionCard
import app.ruhepol.ui.components.ValuePills
import app.ruhepol.ui.theme.LocalBurden
import app.ruhepol.voice.ReadBack
import app.ruhepol.voice.SpeechParser
import app.ruhepol.voice.VoiceRecognizer
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryScreen(
    vm: AppViewModel,
    entries: List<Entry>,
    meds: List<Medication>,
    settings: AppSettings,
    id: Long,
    date: String,
    mood: Int,
    startVoice: Boolean,
    focusHeadache: Boolean,
    onDone: () -> Unit,
    onEditMeds: () -> Unit = {},
) {
    val ctx = LocalContext.current
    val initial = remember(id) {
        entries.firstOrNull { it.id == id && id != 0L } ?: run {
            val dt = if (date.isNotEmpty() && LocalDate.parse(date) != LocalDate.now())
                LocalDate.parse(date).atTime(12, 0) else LocalDateTime.now().withSecond(0).withNano(0)
            Entry(dateTime = dt, wellbeing = mood, headache = if (focusHeadache) Headache(pain = 5) else null,
                symptoms = if (focusHeadache) listOf(SymptomEntry("headache", 2)) else emptyList())
        }
    }
    var e by remember(id) { mutableStateOf(vm.drafts.remove(id) ?: initial) }
    // Beim Bearbeiten bleibt stehen, was gespeichert ist; bei neuem Datum gilt der Plan dieses Tages
    val plan = plannedLabels(if (e.date == initial.date) initial.medsPlan else emptyList(), meds, e.date)
    var finished by remember { mutableStateOf(false) }
    val leave: () -> Unit = { finished = true; onDone() }
    DisposableEffect(id) { onDispose { if (!finished) vm.drafts[id] = e } }
    androidx.activity.compose.BackHandler { leave() }
    var showHead by rememberSaveable { mutableStateOf(focusHeadache || initial.headache != null) }
    var showMore by rememberSaveable { mutableStateOf(initial.sleepHours > 0 || initial.fatigue > 0) }
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    var recognized by remember { mutableStateOf<SpeechParser.Result?>(null) }
    var showDetails by rememberSaveable { mutableStateOf(id != 0L && !startVoice) }

    // ---- Sprache ----
    val voice = remember { VoiceRecognizer(ctx) }
    DisposableEffect(Unit) { onDispose { voice.stop() } }
    var speakNow by remember { mutableStateOf(0) }
    val tts = remember { if (settings.readBack) ReadBack(ctx) else null }
    DisposableEffect(Unit) { onDispose { tts?.shutdown() } }
    fun applyVoice(text: String) {
        val r = SpeechParser.parse(text)
        recognized = r
        speakNow++
        e = merge(e, r, text)
        // Eigene Medikamente erkennen ("Kesimpta gespritzt", "Fampyra genommen")
        val low = text.lowercase()
        val taken = meds.filter { it.active }.notIn(plan, meds).filter { m ->
            val key = m.name.substringBefore(" (").substringBefore(" ").lowercase()
            key.length >= 4 && low.contains(key)
        }.map { listOf(it.name, it.dose).filter { x -> x.isNotBlank() }.joinToString(" ") }
        if (taken.isNotEmpty()) e = e.copy(medsTaken = (e.medsTaken + taken).distinct())
        if (r.headache != null) showHead = true
        if (r.sleepHours > 0 || r.fatigue > 0) showMore = true
    }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) voice.start { applyVoice(it) }
    }
    // Vor der Mikrofon-Berechtigung erklären, wofür sie dient (Google-Play-Regel für Gesundheits-Apps)
    var micInfo by remember { mutableStateOf(false) }
    fun startVoiceInput() {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) voice.start { applyVoice(it) }
        else micInfo = true
    }
    if (micInfo) AlertDialog(
        onDismissRequest = { micInfo = false },
        title = { Text(stringResource(R.string.mic_info_title)) },
        text = { Text(stringResource(R.string.mic_info_text)) },
        confirmButton = { TextButton({ micInfo = false; micPermission.launch(Manifest.permission.RECORD_AUDIO) }) { Text(stringResource(R.string.next)) } },
        dismissButton = { TextButton({ micInfo = false }) { Text(stringResource(R.string.cancel)) } },
    )
    LaunchedEffect(startVoice) { if (startVoice && voice.available) startVoiceInput() }

    val burden = LocalBurden.current
    val intensityLabels = listOf(stringResource(R.string.int_mild), stringResource(R.string.int_moderate), stringResource(R.string.int_strong))
    val intensityColors = listOf(burden.mild, burden.moderate, burden.strong)

    androidx.compose.material3.Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (id == 0L) R.string.entry_new else R.string.entry_edit), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                navigationIcon = { IconButton(onClick = leave) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) } },
                actions = {
                    if (id != 0L) IconButton(onClick = { vm.delete(e); leave() }) { Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.delete)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                Button(
                    onClick = {
                        // Wöchentliches/Monatliches ohne Datum: ab diesem Tag kennt die App den Rhythmus und zeigt das nächste Mal als geplant
                        meds.filter { it.active && it.needsStart() && it.label() in e.medsTaken }.forEach { vm.saveMed(it.copy(start = e.date.toString())) }
                        vm.save(e.copy(medsPlan = plan).consistent().let { c -> if (settings.triggerApplies("cycle")) c else c.copy(triggers = c.triggers - "cycle") }) { leave() }
                    },
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 20.dp, vertical = 12.dp).height(56.dp),
                    shape = MaterialTheme.shapes.large,
                    enabled = !e.isEmpty(),
                ) { Text(stringResource(if (e.isEmpty()) R.string.save_empty else R.string.save), style = MaterialTheme.typography.titleMedium, maxLines = 1) }
            }
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Datum & Zeit
            PillFlow {
                Pill(e.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)), false, { pickDate = true }, leading = Icons.Rounded.CalendarToday)
                Pill(e.dateTime.format(DateTimeFormatter.ofPattern("HH:mm")), false, { pickTime = true }, leading = Icons.Rounded.Schedule)
                // Sprechen ist nur ein Zusatz: Antippen bleibt der Hauptweg
                if (voice.available && !voice.listening) Pill(stringResource(R.string.voice_small), false, ::startVoiceInput, leading = Icons.Rounded.Mic)
            }

            if (voice.listening || recognized != null || voice.error != null) VoiceHero(voice, onStart = ::startVoiceInput, recognized = recognized)

            // Nach dem Sprechen: was erkannt wurde – antippen zum Entfernen
            val summaryLabels = summaryItems(e) { e = it }
            if (recognized != null && !voice.listening) Summary(summaryLabels)
            val heard = stringResource(R.string.readback_prefix)
            val nothing = stringResource(R.string.voice_nothing)
            LaunchedEffect(speakNow) {
                if (speakNow > 0) tts?.speak(if (summaryLabels.isEmpty()) nothing else heard + " " + summaryLabels.joinToString(", ") { it.first })
            }

            // 3. Eine einzige Frage
            SectionCard(title = stringResource(R.string.q_wellbeing)) {
                MoodSelector(e.wellbeing, { e = e.copy(wellbeing = it) })
            }

            // Symptome
            SectionCard(title = stringResource(R.string.q_symptoms), subtitle = stringResource(R.string.q_symptoms_sub)) {
                SymptomCategory.entries.forEach { cat ->
                    val defs = Catalog.symptoms.filter { d -> d.category == cat && (d.key !in settings.hiddenSymptoms || e.symptoms.any { it.key == d.key }) }
                    if (defs.isEmpty()) return@forEach
                    Text(stringResource(cat.label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp, bottom = 8.dp))
                    PillFlow {
                        defs.forEach { d ->
                            val sel = e.symptoms.any { it.key == d.key }
                            Pill(stringResource(d.label), sel, {
                                e = if (sel) {
                                    val rest = e.symptoms.filterNot { it.key == d.key }
                                    // Ohne Kopfschmerz/Migräne gibt es auch keine Kopfschmerz-Details mehr
                                    e.copy(symptoms = rest, headache = if (rest.none { it.key == "headache" || it.key == "migraine" }) null else e.headache)
                                } else e.copy(symptoms = e.symptoms + SymptomEntry(d.key))
                                if (!sel && (d.key == "headache" || d.key == "migraine") && settings.showHeadache) showHead = true
                            })
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }

            // Stärke pro gewähltem Symptom
            if (e.symptoms.isNotEmpty()) SectionCard(title = stringResource(R.string.q_intensity)) {
                e.symptoms.forEachIndexed { idx, s ->
                    val def = Catalog.symptomByKey[s.key]
                    Text(def?.let { stringResource(it.label) } ?: s.key, style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(top = if (idx == 0) 0.dp else 14.dp, bottom = 8.dp))
                    LevelSegments(intensityLabels, s.intensity, { v ->
                        e = e.copy(symptoms = e.symptoms.map { if (it.key == s.key) it.copy(intensity = if (v == 0) 2 else v) else it })
                    }, colors = intensityColors)
                    if (def?.hasSide == true) {
                        Spacer(Modifier.height(8.dp))
                        val sides = listOf(Side.LEFT to R.string.side_left, Side.RIGHT to R.string.side_right, Side.BOTH to R.string.side_both)
                        PillFlow {
                            sides.forEach { (side, label) ->
                                Pill(stringResource(label), s.side == side, {
                                    e = e.copy(symptoms = e.symptoms.map { if (it.key == s.key) it.copy(side = if (it.side == side) Side.NONE else side) else it })
                                })
                            }
                        }
                    }
                }
            }

            // Kopfschmerz / Migräne: nur wenn ausgewählt
            if (settings.showHeadache && e.symptoms.any { it.key == "headache" || it.key == "migraine" }) Collapsible(stringResource(R.string.q_headache), showHead, { showHead = it }) {
                val h = e.headache ?: Headache()
                fun upd(f: (Headache) -> Headache) {
                    val nh = f(h)
                    val hasSym = e.symptoms.any { it.key == "headache" || it.key == "migraine" }
                    e = e.copy(headache = nh, symptoms = if (!hasSym && nh.pain > 0) e.symptoms + SymptomEntry("headache") else e.symptoms)
                }
                Text(stringResource(R.string.head_pain, h.pain), style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(8.dp))
                ValuePills((1..10).map { it.toFloat() to it.toString() }, h.pain.toFloat()) { v -> upd { it.copy(pain = v.toInt()) } }
                Text(stringResource(R.string.head_location), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
                PillFlow {
                    listOf("left" to R.string.side_left, "right" to R.string.side_right, "both" to R.string.side_both,
                        "forehead" to R.string.loc_forehead, "neck" to R.string.loc_neck).forEach { (k, l) ->
                        Pill(stringResource(l), h.location == k, { upd { it.copy(location = if (it.location == k) "" else k) } })
                    }
                }
                Text(stringResource(R.string.head_with), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
                PillFlow {
                    Pill(stringResource(R.string.col_aura), h.aura, { upd { it.copy(aura = !it.aura) } })
                    Pill(stringResource(R.string.col_nausea), h.nausea, { upd { it.copy(nausea = !it.nausea) } })
                    Pill(stringResource(R.string.col_light), h.lightSensitive, { upd { it.copy(lightSensitive = !it.lightSensitive) } })
                    Pill(stringResource(R.string.col_sound), h.soundSensitive, { upd { it.copy(soundSensitive = !it.soundSensitive) } })
                }
                Spacer(Modifier.height(14.dp))
                Text(stringResource(R.string.head_duration, if (h.durationHours % 1f == 0f) h.durationHours.toInt().toString() else h.durationHours.toString()), style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(8.dp))
                ValuePills(listOf(0.5f, 1f, 2f, 3f, 4f, 6f, 8f, 12f, 24f, 48f, 72f).map { it to (if (it == 0.5f) "½ h" else "${it.toInt()} h") }, h.durationHours) { v ->
                    upd { it.copy(durationHours = v) }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(h.acuteMed, { v -> upd { it.copy(acuteMed = v) } }, label = { Text(stringResource(R.string.col_acute_med)) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, shape = MaterialTheme.shapes.medium)
                if (h.acuteMed.isNotBlank()) {
                    Text(stringResource(R.string.col_med_effect), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp, bottom = 8.dp))
                    LevelSegments(listOf(stringResource(R.string.effect_none), stringResource(R.string.effect_some), stringResource(R.string.effect_good)), h.medEffect, { v -> upd { it.copy(medEffect = v) } })
                }
            }

            // Medikamente: Tägliches steht schon drin, alles andere wird angetippt
            val activeMeds = meds.filter { it.active }
            val regular = (plan + e.medsMissed).distinct()
            val extraMeds = activeMeds.notIn(regular, meds)
            SectionCard(title = stringResource(R.string.q_meds)) {
                if (activeMeds.isEmpty() && regular.isEmpty()) Text(stringResource(R.string.meds_none_yet), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (regular.isNotEmpty()) {
                    Text(stringResource(R.string.meds_regular_info), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp))
                    PillFlow {
                        regular.forEach { label ->
                            val missed = label in e.medsMissed
                            Pill(if (missed) stringResource(R.string.meds_missed_pill, label) else label, !missed,
                                { e = e.copy(medsMissed = if (missed) e.medsMissed - label else e.medsMissed + label) },
                                accent = MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }
                if (extraMeds.isNotEmpty()) {
                    Text(stringResource(R.string.meds_extra_title), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = if (regular.isEmpty()) 0.dp else 12.dp, bottom = 8.dp))
                    PillFlow {
                        extraMeds.forEach { m ->
                            val label = m.label()
                            val sel = label in e.medsTaken
                            Pill(label, sel, { e = e.copy(medsTaken = if (sel) e.medsTaken - label else e.medsTaken + label) }, accent = MaterialTheme.colorScheme.tertiary)
                        }
                    }
                    val planned = plannedMeds(entries.filter { it.date == e.date && it.id != id } + e, meds, e.date)
                    if (planned.isNotEmpty()) Text(stringResource(R.string.meds_planned, planned.joinToString(", ") { it.name }),
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                    val undated = extraMeds.filter { it.needsStart() }
                    if (undated.isNotEmpty()) Text(stringResource(R.string.meds_tap_sets_date, undated.joinToString(", ") { it.name }),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                }
                TextButton(onClick = onEditMeds) { Text(stringResource(R.string.meds_edit_list)) }
            }

            // Alles andere nur auf Wunsch
            TextButton(onClick = { showDetails = !showDetails }, modifier = Modifier.fillMaxWidth()) {
                Icon(if (showDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(if (showDetails) R.string.details_hide else R.string.details_show), style = MaterialTheme.typography.titleSmall)
            }
            AnimatedVisibility(showDetails) { Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {

            // Auslöser
            SectionCard(title = stringResource(R.string.q_triggers), subtitle = stringResource(R.string.q_triggers_sub)) {
                PillFlow {
                    Catalog.triggers.filter { settings.triggerApplies(it.key) && (it.key !in settings.hiddenTriggers || it.key in e.triggers) }.forEach { t ->
                        val sel = t.key in e.triggers
                        Pill(stringResource(t.label), sel, { e = e.copy(triggers = if (sel) e.triggers - t.key else e.triggers + t.key) },
                            accent = MaterialTheme.colorScheme.secondary)
                    }
                }
            }

            // Schlaf & Energie
            Collapsible(stringResource(R.string.q_more), showMore, { showMore = it }) {
                Text(stringResource(R.string.q_fatigue), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
                LevelSegments((1..5).map { it.toString() }, e.fatigue, { e = e.copy(fatigue = it) })
                Text(stringResource(R.string.fatigue_scale), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.q_sleep, if (e.sleepHours % 1f == 0f) e.sleepHours.toInt().toString() else e.sleepHours.toString()), style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(8.dp))
                ValuePills((1..12).map { it.toFloat() to "$it h" }, e.sleepHours) { hours ->
                    e = e.copy(sleepHours = hours, sleepQuality = if (hours <= 0f) 0 else e.sleepQuality)
                }
                // Schlafqualität ergibt nur Sinn, wenn überhaupt geschlafen wurde
                if (e.sleepHours > 0f) {
                    Text(stringResource(R.string.q_sleep_quality), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
                    LevelSegments((1..5).map { it.toString() }, e.sleepQuality, { e = e.copy(sleepQuality = it) })
                }
            }

            // Schub
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.q_relapse), style = MaterialTheme.typography.bodyLarge)
                        Text(stringResource(R.string.q_relapse_sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(e.relapse, { e = e.copy(relapse = it) })
                }
            }

            OutlinedTextField(
                e.note, { e = e.copy(note = it) }, label = { Text(stringResource(R.string.col_note)) },
                modifier = Modifier.fillMaxWidth(), minLines = 3, shape = MaterialTheme.shapes.medium,
            )
            } }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (pickDate) {
        val st = rememberDatePickerState(initialSelectedDateMillis = e.date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = { TextButton({
                st.selectedDateMillis?.let { ms ->
                    val d = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                    if (!d.isAfter(LocalDate.now())) e = e.copy(dateTime = d.atTime(e.dateTime.toLocalTime()))
                }
                pickDate = false
            }) { Text(stringResource(R.string.ok)) } },
            dismissButton = { TextButton({ pickDate = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(st) }
    }
    if (pickTime) {
        val st = rememberTimePickerState(e.dateTime.hour, e.dateTime.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickTime = false },
            confirmButton = { TextButton({ e = e.copy(dateTime = e.date.atTime(LocalTime.of(st.hour, st.minute))); pickTime = false }) { Text(stringResource(R.string.ok)) } },
            dismissButton = { TextButton({ pickTime = false }) { Text(stringResource(R.string.cancel)) } },
            text = { TimePicker(st) },
        )
    }
}

private fun merge(e: Entry, r: SpeechParser.Result, text: String): Entry {
    val syms = e.symptoms.associateBy { it.key }.toMutableMap()
    r.symptoms.forEach { s ->
        val old = syms[s.key]
        syms[s.key] = if (old == null) s else old.copy(intensity = maxOf(old.intensity, s.intensity), side = if (s.side != Side.NONE) s.side else old.side)
    }
    return e.copy(
        symptoms = syms.values.toList(),
        headache = r.headache?.let { nh ->
            val oh = e.headache
            if (oh == null) nh else oh.copy(
                pain = if (nh.pain > 0) nh.pain else oh.pain,
                location = nh.location.ifEmpty { oh.location },
                aura = oh.aura || nh.aura, nausea = oh.nausea || nh.nausea,
                lightSensitive = oh.lightSensitive || nh.lightSensitive, soundSensitive = oh.soundSensitive || nh.soundSensitive,
                durationHours = if (nh.durationHours > 0) nh.durationHours else oh.durationHours,
                acuteMed = nh.acuteMed.ifEmpty { oh.acuteMed },
            )
        } ?: e.headache,
        triggers = (e.triggers + r.triggers).distinct(),
        wellbeing = if (r.wellbeing > 0) r.wellbeing else e.wellbeing,
        fatigue = if (r.fatigue > 0) r.fatigue else e.fatigue,
        sleepHours = if (r.sleepHours > 0) r.sleepHours else e.sleepHours,
        relapse = e.relapse || r.relapse,
        voiceTranscript = listOf(e.voiceTranscript, text).filter { it.isNotBlank() }.joinToString("\n"),
    )
}

@Composable
private fun VoiceHero(voice: VoiceRecognizer, onStart: () -> Unit, recognized: SpeechParser.Result?) {
    val pulse by animateFloatAsState(1f + voice.level * 0.35f, label = "pulse")
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(if (voice.listening) R.string.voice_listening else R.string.voice_title),
                style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(120.dp)) {
                if (voice.listening) Box(Modifier.size(104.dp).scale(pulse).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)))
                FilledIconButton(
                    onClick = { if (voice.listening) voice.finish() else onStart() },
                    modifier = Modifier.size(88.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                ) { Icon(if (voice.listening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    stringResource(if (voice.listening) R.string.voice_done else R.string.action_speak), Modifier.size(40.dp)) }
            }
            Spacer(Modifier.height(14.dp))
            if (voice.listening) {
                Text(voice.text.ifBlank { "…" }, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Button(onClick = { voice.finish() }, shape = MaterialTheme.shapes.large) {
                    Text(stringResource(R.string.voice_done), style = MaterialTheme.typography.titleMedium)
                }
            } else {
                Text(
                    when {
                        recognized == null -> stringResource(R.string.voice_hint)
                        recognized.isEmpty -> stringResource(R.string.voice_nothing)
                        else -> stringResource(R.string.voice_found_simple)
                    },
                    style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                )
                if (recognized != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(R.string.voice_again), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                }
            }
            voice.error?.let {
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.voice_error), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            }
        }
    }
}

/** Alle Angaben eines Eintrags als kurze Texte, jeweils mit einer Aktion zum Entfernen. */
@Composable
private fun summaryItems(e: Entry, onChange: (Entry) -> Unit): List<Pair<String, () -> Unit>> {
    val items = mutableListOf<Pair<String, () -> Unit>>()
    val moods = listOf(R.string.mood_1, R.string.mood_2, R.string.mood_3, R.string.mood_4, R.string.mood_5).map { stringResource(it) }
    val ints = listOf(stringResource(R.string.int_mild), stringResource(R.string.int_moderate), stringResource(R.string.int_strong))
    if (e.wellbeing in 1..5) items += moods[e.wellbeing - 1] to { onChange(e.copy(wellbeing = 0)) }
    e.headache?.takeIf { it.pain > 0 }?.let { h ->
        items += stringResource(R.string.summary_headache, h.pain) to { onChange(e.copy(headache = null, symptoms = e.symptoms.filterNot { it.key == "headache" || it.key == "migraine" })) }
    }
    e.symptoms.filterNot { e.headache != null && (it.key == "headache" || it.key == "migraine") }.forEach { s ->
        val label = Catalog.symptomByKey[s.key]?.let { stringResource(it.label) } ?: s.key
        items += "$label · ${ints[(s.intensity - 1).coerceIn(0, 2)]}" to { onChange(e.copy(symptoms = e.symptoms.filterNot { it.key == s.key })) }
    }
    e.triggers.forEach { t ->
        val label = Catalog.triggerByKey[t]?.let { stringResource(it.label) } ?: t
        items += label to { onChange(e.copy(triggers = e.triggers - t)) }
    }
    if (e.sleepHours > 0) items += stringResource(R.string.summary_sleep, if (e.sleepHours % 1f == 0f) e.sleepHours.toInt().toString() else e.sleepHours.toString()) to { onChange(e.copy(sleepHours = 0f)) }
    if (e.relapse) items += stringResource(R.string.summary_relapse) to { onChange(e.copy(relapse = false)) }
    return items
}

/** Übersicht über alles, was eingetragen ist. Antippen entfernt eine Angabe wieder. */
@Composable
private fun Summary(items: List<Pair<String, () -> Unit>>) {
    if (items.isEmpty()) return
    SectionCard(title = stringResource(R.string.summary_title), subtitle = stringResource(R.string.summary_sub)) {
        PillFlow {
            items.forEach { (label, remove) ->
                Pill(label, false, remove, leading = Icons.Rounded.Close)
            }
        }
    }
}

@Composable
private fun Collapsible(title: String, open: Boolean, onToggle: (Boolean) -> Unit, content: @Composable () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, contentColor = MaterialTheme.colorScheme.onSurface, modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).clickable { onToggle(!open) }.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AnimatedVisibility(open) { Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) { content() } }
        }
    }
}
