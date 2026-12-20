package app.ruhepol.ui.screens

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
)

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
