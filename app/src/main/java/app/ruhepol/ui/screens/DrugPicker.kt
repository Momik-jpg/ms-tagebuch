package app.ruhepol.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.remember
import app.ruhepol.data.DrugFreq
import app.ruhepol.ui.components.Pill
import app.ruhepol.ui.components.PillFlow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.ruhepol.R
import app.ruhepol.data.Medication
import app.ruhepol.data.MsDrug
import app.ruhepol.data.MsDrugs
import app.ruhepol.ui.components.SettingRow

/** Medikament aus der Liste in einen Eintrag „Meine Medikamente“ umwandeln (Texte in der App-Sprache). */
fun MsDrug.toMedication(ctx: android.content.Context) = Medication(
    name = name,
    dose = listOf(dose, ctx.getString(form.label)).filter { it.isNotBlank() }.joinToString(" · "),
    schedule = ctx.getString(freq.label),
    amount = "1",
)

private val AMOUNTS = listOf("½", "1", "1½", "2", "3", "4")
private val COMMON_FREQ = listOf(DrugFreq.DAILY, DrugFreq.TWICE_DAILY, DrugFreq.THREE_DAILY, DrugFreq.WEEKLY, DrugFreq.MONTHLY, DrugFreq.EVERY_6_MONTHS, DrugFreq.AS_NEEDED)

/**
 * Ein Medikament anlegen oder ändern: Menge pro Einnahme und Häufigkeit per Antippen,
 * Stärke und Zeitpunkt bei Bedarf als Text. Scrollt auf kleinen Bildschirmen.
 */
@Composable
fun MedEditDialog(m: Medication, onSave: (Medication) -> Unit, onDelete: (() -> Unit)?, onDismiss: () -> Unit) {
    var name by remember(m) { mutableStateOf(m.name) }
    var dose by remember(m) { mutableStateOf(m.dose) }
    var sched by remember(m) { mutableStateOf(m.schedule) }
    var amount by remember(m) { mutableStateOf(m.amount) }
    val freqLabels = COMMON_FREQ.map { stringResource(it.label) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (m.id == 0L) R.string.meds_add else R.string.meds_edit)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.meds_name)) }, singleLine = true)
                Text(stringResource(R.string.meds_amount), style = MaterialTheme.typography.titleSmall)
                PillFlow { AMOUNTS.forEach { a -> Pill(a, amount == a, { amount = if (amount == a) "" else a }) } }
                OutlinedTextField(dose, { dose = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.meds_dose)) }, singleLine = true)
                Text(stringResource(R.string.meds_how_often), style = MaterialTheme.typography.titleSmall)
                PillFlow { freqLabels.forEach { f -> Pill(f, sched == f, { sched = if (sched == f) "" else f }) } }
                OutlinedTextField(sched, { sched = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.meds_schedule)) }, singleLine = true)
                if (onDelete != null) TextButton(onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.error); Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.meds_remove), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton({ onSave(m.copy(name = name.trim(), dose = dose.trim(), schedule = sched.trim(), amount = amount)) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Alphabetische Liste mit Suche. Ausgewählte Medikamente sind abgehakt. */
@Composable
fun DrugPicker(selectedNames: Set<String>, onToggle: (MsDrug, Boolean) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val list = MsDrugs.search(query)
    Column {
        OutlinedTextField(
            query, { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            label = { Text(stringResource(R.string.drug_search)) }, shape = MaterialTheme.shapes.medium,
        )
        Spacer(Modifier.height(8.dp))
        var letter = ' '
        list.forEach { d ->
            val l = d.brand.first().uppercaseChar()
            if (l != letter) {
                letter = l
                Text(l.toString(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 12.dp, bottom = 2.dp, start = 4.dp))
            }
            val sel = d.name in selectedNames
            val details = buildList {
                if (d.dose.isNotBlank()) add(d.dose)
                add(stringResource(d.form.label))
                add(stringResource(d.freq.label))
                add(stringResource(d.purpose.label) + if (d.offLabel) " (off-label)" else "")
            }.joinToString(" · ")
            SettingRow(d.name, details, null, onClick = { onToggle(d, !sel) }) {
                Checkbox(sel, { onToggle(d, it) })
            }
        }
        if (list.isEmpty()) Text(stringResource(R.string.drug_none), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(8.dp))
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.drug_disclaimer), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun rememberDrugToggle(meds: List<Medication>, onAdd: (Medication) -> Unit, onRemove: (Long) -> Unit): (MsDrug, Boolean) -> Unit {
    val ctx = LocalContext.current
    return { d, on ->
        val existing = meds.firstOrNull { it.name == d.name }
        if (on && existing == null) onAdd(d.toMedication(ctx))
        if (!on && existing != null) onRemove(existing.id)
    }
}
