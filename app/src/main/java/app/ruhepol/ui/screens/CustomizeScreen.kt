package app.ruhepol.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.ruhepol.R
import app.ruhepol.data.AppSettings
import app.ruhepol.data.Catalog
import app.ruhepol.data.SymptomCategory
import app.ruhepol.ui.AppViewModel
import app.ruhepol.ui.components.SectionCard
import app.ruhepol.ui.components.SettingRow
import app.ruhepol.ui.components.SwitchRow

/** Hier wählt man aus, welche Symptome und Auslöser in der Auswahl erscheinen. */
@Composable
fun CustomizeScreen(vm: AppViewModel, s: AppSettings, onMeds: () -> Unit, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
            Text(stringResource(R.string.set_choices_symptoms), style = MaterialTheme.typography.headlineMedium)
        }
        Text(stringResource(R.string.choices_intro), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)

        SymptomCategory.entries.forEach { cat ->
            SectionCard(title = stringResource(cat.label)) {
                Catalog.symptoms.filter { it.category == cat }.forEach { d ->
                    SwitchRow(stringResource(d.label), null, null, d.key !in s.hiddenSymptoms) { on ->
                        vm.updateSettings { it.copy(hiddenSymptoms = if (on) it.hiddenSymptoms - d.key else it.hiddenSymptoms + d.key) }
                    }
                }
            }
        }

        SectionCard(title = stringResource(R.string.q_triggers)) {
            Catalog.triggers.filter { s.triggerApplies(it.key) }.forEach { t ->
                SwitchRow(stringResource(t.label), null, null, t.key !in s.hiddenTriggers) { on ->
                    vm.updateSettings { it.copy(hiddenTriggers = if (on) it.hiddenTriggers - t.key else it.hiddenTriggers + t.key) }
                }
            }
        }

        SectionCard(title = stringResource(R.string.set_meds)) {
            SettingRow(stringResource(R.string.set_meds_manage), stringResource(R.string.set_meds_manage_sub), Icons.Outlined.Medication, onClick = onMeds)
        }

        TextButton(onClick = { vm.updateSettings { it.copy(hiddenSymptoms = emptySet(), hiddenTriggers = emptySet()) } }) {
            Text(stringResource(R.string.choices_reset))
        }
        Spacer(Modifier.height(24.dp))
    }
}
