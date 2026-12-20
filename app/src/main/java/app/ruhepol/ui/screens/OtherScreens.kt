package app.ruhepol.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.outlined.Person
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.ruhepol.R
import app.ruhepol.data.AppSettings
import app.ruhepol.data.Entry
import app.ruhepol.data.Medication
import app.ruhepol.export.ExportFormat
import app.ruhepol.reminder.Reminders
import app.ruhepol.ui.AppViewModel
import app.ruhepol.ui.components.Pill
import app.ruhepol.ui.components.PillFlow
import app.ruhepol.ui.components.SectionCard
import app.ruhepol.ui.components.SettingRow
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubScaffold(title: String, onBack: () -> Unit, bottom: @Composable () -> Unit = {}, content: @Composable () -> Unit) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = bottom,
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            content()
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ---------------- Export ----------------
@Composable
fun ExportScreen(vm: AppViewModel, entries: List<Entry>, onBack: () -> Unit) {
    var range by rememberSaveable { mutableIntStateOf(2) }
    var format by rememberSaveable { mutableStateOf(ExportFormat.PDF) }
    var migraineOnly by rememberSaveable { mutableStateOf(false) }
    var result by remember { mutableStateOf<Boolean?>(null) }
    val today = LocalDate.now()
    val first = entries.minOfOrNull { it.date } ?: today
    val ranges = listOf(
        R.string.exp_30 to (today.minusDays(29) to today),
        R.string.exp_90 to (today.minusDays(89) to today),
        R.string.exp_year to (today.withDayOfYear(1) to today),
        R.string.exp_last_year to (today.minusYears(1).withDayOfYear(1) to today.withDayOfYear(1).minusDays(1)),
        R.string.exp_all to (first to today),
    )
    val (from, to) = ranges[range].second
    val isHead = { e: Entry -> (e.headache?.pain ?: 0) > 0 || e.symptoms.any { it.key == "headache" || it.key == "migraine" } }
    val count = entries.count { !it.date.isBefore(from) && !it.date.isAfter(to) && (!migraineOnly || isHead(it)) }

    val launchers = ExportFormat.entries.associateWith { f ->
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(f.mime)) { uri ->
            if (uri != null) vm.export(f, from, to, uri, migraineOnly) { ok -> result = ok }
        }
    }

    SubScaffold(stringResource(R.string.set_export), onBack, bottom = {
        Button(
            onClick = { launchers.getValue(format).launch("ruhepol-${if (migraineOnly) "migraene-" else ""}${from}_${to}.${format.ext}") },
            enabled = count > 0,
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp).height(56.dp),
            shape = MaterialTheme.shapes.large,
        ) { Text(stringResource(R.string.exp_button, count)) }
    }) {
        SectionCard(title = stringResource(R.string.exp_kind)) {
            FormatRow(Icons.Rounded.Description, stringResource(R.string.exp_kind_all), stringResource(R.string.exp_kind_all_sub), !migraineOnly) { migraineOnly = false }
            FormatRow(Icons.Rounded.Bolt, stringResource(R.string.exp_kind_migraine), stringResource(R.string.exp_kind_migraine_sub), migraineOnly) { migraineOnly = true }
        }
        SectionCard(title = stringResource(R.string.exp_period)) {
            PillFlow { ranges.forEachIndexed { i, (l, _) -> Pill(stringResource(l), range == i, { range = i }) } }
        }
        SectionCard(title = stringResource(R.string.exp_format)) {
            listOf(
                Triple(ExportFormat.PDF, R.string.fmt_pdf, Icons.Rounded.PictureAsPdf) to R.string.fmt_pdf_sub,
                Triple(ExportFormat.XLSX, R.string.fmt_xlsx, Icons.Rounded.GridOn) to R.string.fmt_xlsx_sub,
                Triple(ExportFormat.DOCX, R.string.fmt_docx, Icons.Rounded.Description) to R.string.fmt_docx_sub,
                Triple(ExportFormat.CSV, R.string.fmt_csv, Icons.Rounded.TableChart) to R.string.fmt_csv_sub,
            ).forEach { (t, sub) ->
                FormatRow(t.third, stringResource(t.second), stringResource(sub), format == t.first) { format = t.first }
            }
        }
        Text(stringResource(R.string.exp_warning), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    result?.let { ok ->
        AlertDialog(onDismissRequest = { result = null },
            text = { Text(stringResource(if (ok) R.string.exp_ok else R.string.exp_fail)) },
            confirmButton = { TextButton({ result = null }) { Text(stringResource(R.string.ok)) } })
    }
}

@Composable
private fun FormatRow(icon: ImageVector, title: String, sub: String, selected: Boolean, onClick: () -> Unit) {
    SettingRow(title, sub, icon, onClick = onClick) {
        androidx.compose.material3.RadioButton(selected, onClick)
    }
}

// ---------------- Medikamente ----------------
@Composable
fun MedicationsScreen(meds: List<Medication>, vm: AppViewModel, onBack: () -> Unit) {
    var edit by remember { mutableStateOf<Medication?>(null) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val toggleDrug = rememberDrugToggle(meds, onAdd = { vm.saveMed(it) }, onRemove = { vm.deleteMed(it) })
    SubScaffold(stringResource(R.string.set_meds), onBack) {
        Text(stringResource(R.string.meds_intro), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SectionCard {
            if (meds.isEmpty()) Text(stringResource(R.string.meds_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            meds.forEach { m ->
                SettingRow(m.name, listOf(m.dose, m.schedule).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { null }, onClick = { edit = m }) {
                    Switch(m.active, { vm.saveMed(m.copy(active = it)) })
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.FilledTonalButton({ picking = !picking }) {
                    Icon(Icons.Rounded.Search, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.drug_pick))
                }
                OutlinedButton({ edit = Medication(name = "") }) {
                    Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.meds_own))
                }
            }
        }
        if (picking) SectionCard(title = stringResource(R.string.drug_pick)) {
            DrugPicker(meds.map { it.name }.toSet(), toggleDrug)
        }
    }
    edit?.let { m ->
        var name by remember(m) { mutableStateOf(m.name) }
        var dose by remember(m) { mutableStateOf(m.dose) }
        var sched by remember(m) { mutableStateOf(m.schedule) }
        AlertDialog(
            onDismissRequest = { edit = null },
            title = { Text(stringResource(if (m.id == 0L) R.string.meds_add else R.string.meds_edit)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.meds_name)) }, singleLine = true)
                    OutlinedTextField(dose, { dose = it }, label = { Text(stringResource(R.string.meds_dose)) }, singleLine = true)
                    OutlinedTextField(sched, { sched = it }, label = { Text(stringResource(R.string.meds_schedule)) }, singleLine = true)
                    if (m.id != 0L) TextButton({ vm.deleteMed(m.id); edit = null }) {
                        Icon(Icons.Rounded.DeleteOutline, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = { TextButton({ vm.saveMed(m.copy(name = name.trim(), dose = dose.trim(), schedule = sched.trim())); edit = null }, enabled = name.isNotBlank()) { Text(stringResource(R.string.save)) } },
            dismissButton = { TextButton({ edit = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

// ---------------- Datenschutz ----------------
@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    SubScaffold(stringResource(R.string.privacy_title), onBack) {
        Text(stringResource(R.string.privacy_text), style = MaterialTheme.typography.bodyMedium)
    }
}

// ---------------- Sperre ----------------
@Composable
fun LockScreen(onUnlock: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(88.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Lock, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.lock_title), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.lock_text), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(32.dp))
        Button(onUnlock, Modifier.height(56.dp).fillMaxWidth(), shape = MaterialTheme.shapes.large) { Text(stringResource(R.string.lock_button)) }
    }
}

// ---------------- Einführung ----------------
@Composable
fun OnboardingScreen(vm: AppViewModel, s: AppSettings) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var consent by rememberSaveable { mutableStateOf(false) }
    var disclaimer by rememberSaveable { mutableStateOf(false) }
    val notif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val meds by vm.meds.collectAsStateWithLifecycle()
    val toggleDrug = rememberDrugToggle(meds, onAdd = { vm.saveMed(it) }, onRemove = { vm.deleteMed(it) })
    val last = 3

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(28.dp),
    ) {
        Spacer(Modifier.height(32.dp))
        val icon = listOf(Icons.Outlined.Spa, Icons.Outlined.Shield, Icons.Outlined.Person, Icons.Rounded.Add)[step]
        Box(Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(34.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Spacer(Modifier.height(28.dp))
        when (step) {
            0 -> {
                Text(stringResource(R.string.ob1_title), style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.ob1_text), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            1 -> {
                Text(stringResource(R.string.ob2_title), style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.ob2_text), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(20.dp))
                CheckRow(consent, { consent = it }, stringResource(R.string.ob2_consent))
                CheckRow(disclaimer, { disclaimer = it }, stringResource(R.string.ob2_disclaimer))
            }
            2 -> {
                Text(stringResource(R.string.ob_about_title), style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(20.dp))
                Text(stringResource(R.string.set_sex), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.ob_sex_sub), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                SexSelector(s.sex) { v -> vm.updateSettings { it.copy(sex = v) } }
                Spacer(Modifier.height(28.dp))
                Text(stringResource(R.string.ob_meds_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.ob_meds_sub), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                DrugPicker(meds.map { it.name }.toSet(), toggleDrug)
            }
            else -> {
                Text(stringResource(R.string.ob3_title), style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.ob3_text), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(40.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                (0..last).forEach { i ->
                    Box(Modifier.size(if (i == step) 22.dp else 8.dp, 8.dp).clip(CircleShape)
                        .background(if (i == step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant))
                }
            }
            Button(
                onClick = {
                    if (step < last) step++ else {
                        if (Build.VERSION.SDK_INT >= 33) notif.launch(Manifest.permission.POST_NOTIFICATIONS)
                        vm.updateSettings { it.copy(onboarded = true, consentVersion = 1, reminderEnabled = true) }
                    }
                },
                // Einwilligung ist Pflicht; Geschlecht ebenfalls (nur für passende Auswahl, „Divers“ möglich)
                enabled = when (step) { 1 -> consent && disclaimer; 2 -> s.sex != app.ruhepol.data.Sex.UNSET; else -> true },
                modifier = Modifier.height(52.dp), shape = MaterialTheme.shapes.large,
            ) { Text(stringResource(if (step < last) R.string.next else R.string.ob_start)) }
        }
    }
}

@Composable
private fun CheckRow(checked: Boolean, onChange: (Boolean) -> Unit, text: String) {
    Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
        Checkbox(checked, onChange)
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 12.dp))
    }
}
