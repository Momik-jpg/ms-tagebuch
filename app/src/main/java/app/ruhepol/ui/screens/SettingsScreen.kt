package app.ruhepol.ui.screens

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Screenshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import app.ruhepol.BuildConfig
import app.ruhepol.MainActivity
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import app.ruhepol.ui.components.Pill
import app.ruhepol.ui.components.PillFlow
import app.ruhepol.R
import app.ruhepol.data.AppSettings
import app.ruhepol.data.ReminderSlot
import app.ruhepol.data.ThemeMode
import app.ruhepol.reminder.Reminders
import app.ruhepol.ui.AppViewModel
import app.ruhepol.ui.Routes
import app.ruhepol.ui.components.SectionCard
import app.ruhepol.ui.components.SettingRow
import app.ruhepol.ui.components.SwitchRow
import java.time.LocalDate

fun Context.findActivity(): MainActivity? {
    var c: Context = this
    while (c is ContextWrapper) { if (c is MainActivity) return c; c = c.baseContext }
    return null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: AppViewModel, s: AppSettings, nav: NavController, section: String? = null) {
    val ctx = LocalContext.current
    var timeDialog by remember { mutableStateOf<Int?>(null) } // 1 = Tagebuch, 2 = Medikamente
    var toast by remember { mutableStateOf<String?>(null) }
    var wipeStep by remember { mutableStateOf(0) }
    var backupUri by remember { mutableStateOf<Uri?>(null) }
    var restoreUri by remember { mutableStateOf<Uri?>(null) }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri -> backupUri = uri }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> restoreUri = uri }

    val msgSaved = stringResource(R.string.backup_ok)
    val msgFail = stringResource(R.string.backup_fail)
    val msgRestored = stringResource(R.string.restore_ok)
    val msgRestoreFail = stringResource(R.string.restore_fail)
    val msgNoLock = stringResource(R.string.lock_unavailable)

    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val sectionTitle = when (section) {
            "appearance" -> R.string.set_appearance; "reminders" -> R.string.set_reminders; "choices" -> R.string.set_choices
            "security" -> R.string.set_security; "data" -> R.string.set_data; "about" -> R.string.set_legal; else -> R.string.tab_settings
        }
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (section != null) IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
            Text(stringResource(sectionTitle), style = if (section == null) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineSmall)
        }

        // Übersicht wie in den Android-Einstellungen: wenige klare Bereiche
        if (section == null) SectionCard {
            fun go(sec: String) = nav.navigate(Routes.settings(sec))
            val times = ReminderSlot.entries.filter { s.isOn(it) && it != ReminderSlot.NIGHT }.joinToString(" · ") { "%d:%02d".format(s.minutes(it) / 60, s.minutes(it) % 60) }
            SettingRow(stringResource(R.string.set_appearance), stringResource(R.string.set_appearance_sum), Icons.Outlined.Palette, onClick = { go("appearance") })
            SettingRow(stringResource(R.string.set_reminders), if (s.reminderEnabled && times.isNotEmpty()) times else stringResource(R.string.off), Icons.Outlined.NotificationsActive, onClick = { go("reminders") })
            SettingRow(stringResource(R.string.set_choices), stringResource(R.string.set_choices_sum), Icons.Outlined.Tune, onClick = { go("choices") })
            SettingRow(stringResource(R.string.set_security), stringResource(R.string.set_security_sum), Icons.Outlined.Fingerprint, onClick = { go("security") })
            SettingRow(stringResource(R.string.set_data), backupHint(s) ?: stringResource(R.string.set_data_sum), Icons.Outlined.Description, onClick = { go("data") })
            SettingRow(stringResource(R.string.set_legal), stringResource(R.string.set_legal_sum), Icons.Outlined.Info, onClick = { go("about") })
        }

        if (section == "appearance") SectionCard {
            PillFlow {
                listOf(ThemeMode.SYSTEM to R.string.theme_system, ThemeMode.LIGHT to R.string.theme_light, ThemeMode.DARK to R.string.theme_dark, ThemeMode.CAT to R.string.theme_cat, ThemeMode.CAT_DARK to R.string.theme_cat_dark).forEach { (m, l) ->
                    Pill(stringResource(l), s.theme == m, { vm.updateSettings { it.copy(theme = m) } })
                }
            }
            Spacer(Modifier.height(8.dp))
            SwitchRow(stringResource(R.string.set_calm), stringResource(R.string.set_calm_sub), Icons.Outlined.Spa, s.calmMode) { v -> vm.updateSettings { it.copy(calmMode = v) } }
            SwitchRow(stringResource(R.string.set_large), null, Icons.Outlined.FormatSize, s.largeText) { v -> vm.updateSettings { it.copy(largeText = v) } }
            SwitchRow(stringResource(R.string.set_contrast), stringResource(R.string.set_contrast_sub), Icons.Outlined.Contrast, s.highContrast) { v -> vm.updateSettings { it.copy(highContrast = v) } }
            SwitchRow(stringResource(R.string.set_readback), stringResource(R.string.set_readback_sub), Icons.Outlined.RecordVoiceOver, s.readBack) { v -> vm.updateSettings { it.copy(readBack = v) } }
            SettingRow(stringResource(R.string.set_language), stringResource(R.string.set_language_sub), Icons.Outlined.Language, onClick = {
                val intent = if (Build.VERSION.SDK_INT >= 33) Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", ctx.packageName, null))
                else Intent(Settings.ACTION_LOCALE_SETTINGS)
                runCatching { ctx.startActivity(intent) }
            })
        }

        if (section == "reminders") SectionCard {
            SwitchRow(stringResource(R.string.set_reminder), stringResource(R.string.set_reminder_sub), Icons.Outlined.NotificationsActive, s.reminderEnabled) { v ->
                if (v && Build.VERSION.SDK_INT >= 33 && !Reminders.canNotify(ctx)) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                vm.updateSettings { it.copy(reminderEnabled = v) }
            }
            if (s.reminderEnabled) {
                val slotNames = mapOf(
                    ReminderSlot.MORNING to R.string.slot_morning, ReminderSlot.NOON to R.string.slot_noon,
                    ReminderSlot.EVENING to R.string.slot_evening, ReminderSlot.NIGHT to R.string.slot_night,
                )
                ReminderSlot.entries.forEach { sl ->
                    val m = s.minutes(sl)
                    val time = "%02d:%02d".format(m / 60, m % 60)
                    SettingRow(
                        stringResource(slotNames.getValue(sl)),
                        if (sl == ReminderSlot.NIGHT) stringResource(R.string.slot_night_sub, time) else time,
                        Icons.Outlined.Schedule, onClick = { timeDialog = 10 + sl.ordinal },
                    ) {
                        androidx.compose.material3.Switch(checked = s.isOn(sl), onCheckedChange = { v ->
                            vm.updateSettings { it.copy(slotOn = it.slotOn + (sl to v)) }
                        })
                    }
                }
                SwitchRow(stringResource(R.string.set_only_missing), stringResource(R.string.set_only_missing_sub), null, s.reminderOnlyIfMissing) { v -> vm.updateSettings { it.copy(reminderOnlyIfMissing = v) } }
            }
            SwitchRow(stringResource(R.string.set_med_reminder), null, Icons.Outlined.Medication, s.medReminderEnabled) { v ->
                if (v && Build.VERSION.SDK_INT >= 33 && !Reminders.canNotify(ctx)) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                vm.updateSettings { it.copy(medReminderEnabled = v) }
            }
            if (s.medReminderEnabled) SettingRow(stringResource(R.string.set_time), "%02d:%02d".format(s.medReminderHour, s.medReminderMinute), Icons.Outlined.Schedule, onClick = { timeDialog = 2 })
            TextButton({ Reminders.showDiary(ctx, cat = s.theme.isCat) }) { Text(stringResource(R.string.set_test_notification)) }
        }

        if (section == "choices") SectionCard {
            Text(stringResource(R.string.set_sex), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(stringResource(R.string.set_sex_sub), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            SexSelector(s.sex) { v -> vm.updateSettings { it.copy(sex = v) } }
            Spacer(Modifier.height(8.dp))
            SettingRow(stringResource(R.string.set_choices_symptoms), stringResource(R.string.set_choices_symptoms_sub), Icons.Outlined.Tune, onClick = { nav.navigate(Routes.CUSTOMIZE) })
            SettingRow(stringResource(R.string.set_meds_manage), stringResource(R.string.set_meds_manage_sub), Icons.Outlined.Medication, onClick = { nav.navigate(Routes.MEDS) })
            SwitchRow(stringResource(R.string.set_headache), stringResource(R.string.set_headache_sub), Icons.Outlined.Psychology, s.showHeadache) { v -> vm.updateSettings { it.copy(showHeadache = v) } }
        }

        if (section == "security") SectionCard(subtitle = stringResource(R.string.set_security_sub)) {
            SwitchRow(stringResource(R.string.set_screenshots), stringResource(R.string.set_screenshots_sub), Icons.Outlined.Screenshot, s.allowScreenshots) { v ->
                vm.updateSettings { it.copy(allowScreenshots = v) }
            }
            SwitchRow(stringResource(R.string.set_lock), stringResource(R.string.set_lock_sub), Icons.Outlined.Fingerprint, s.appLock) { v ->
                val act = ctx.findActivity()
                if (v) {
                    if (act?.canUseLock() == true) act.promptUnlock { vm.updateSettings { it.copy(appLock = true) } } else toast = msgNoLock
                } else {
                    // Ausschalten nur nach Bestätigung durch die berechtigte Person
                    act?.promptUnlock { vm.updateSettings { it.copy(appLock = false) } }
                }
            }
        }

        if (section == "data") SectionCard {
            SettingRow(stringResource(R.string.set_export), stringResource(R.string.set_export_sub), Icons.Outlined.Description, onClick = { nav.navigate(Routes.EXPORT) })
            SettingRow(stringResource(R.string.set_backup), backupStatus(s) + "\n" + stringResource(R.string.set_backup_sub), Icons.Outlined.Backup, onClick = {
                backupLauncher.launch("ruhepol-${LocalDate.now()}.ruhepol")
            })
            SettingRow(stringResource(R.string.sync_title), stringResource(R.string.sync_row_sub), Icons.Outlined.Sync, onClick = { nav.navigate(Routes.SYNC) })
            SettingRow(stringResource(R.string.set_restore), stringResource(R.string.set_restore_sub), Icons.Outlined.Restore, onClick = { restoreLauncher.launch(arrayOf("*/*")) })
            SettingRow(stringResource(R.string.set_wipe), stringResource(R.string.set_wipe_sub), Icons.Outlined.DeleteForever, onClick = { wipeStep = 1 })
        }

        if (section == "about") SectionCard {
            SettingRow(stringResource(R.string.tut_title), stringResource(R.string.tut_title_sub), Icons.Outlined.School, onClick = { nav.navigate(Routes.TUTORIAL) })
            SettingRow(stringResource(R.string.privacy_title), null, Icons.Outlined.Policy, onClick = { nav.navigate(Routes.PRIVACY) })
            SettingRow(stringResource(R.string.about_title), stringResource(R.string.about_text, BuildConfig.VERSION_NAME), Icons.Outlined.Info)
        }
        Spacer(Modifier.height(24.dp))
    }

    timeDialog?.let { which ->
        val slot = ReminderSlot.entries.getOrNull(which - 10)
        val st = rememberTimePickerState(
            slot?.let { s.minutes(it) / 60 } ?: s.medReminderHour,
            slot?.let { s.minutes(it) % 60 } ?: s.medReminderMinute, is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { timeDialog = null },
            confirmButton = { TextButton({
                vm.updateSettings {
                    if (slot != null) it.copy(slotMinutes = it.slotMinutes + (slot to st.hour * 60 + st.minute))
                    else it.copy(medReminderHour = st.hour, medReminderMinute = st.minute)
                }
                timeDialog = null
            }) { Text(stringResource(R.string.ok)) } },
            dismissButton = { TextButton({ timeDialog = null }) { Text(stringResource(R.string.cancel)) } },
            text = { TimePicker(st) },
        )
    }

    backupUri?.let { uri ->
        PasswordDialog(stringResource(R.string.backup_pw_title), stringResource(R.string.backup_pw_text), confirm = true,
            onDismiss = { backupUri = null }) { pw ->
            vm.backup(uri, pw) { ok -> toast = if (ok) msgSaved else msgFail }
            backupUri = null
        }
    }
    restoreUri?.let { uri ->
        PasswordDialog(stringResource(R.string.restore_pw_title), stringResource(R.string.restore_pw_text), confirm = false,
            onDismiss = { restoreUri = null }) { pw ->
            vm.restore(uri, pw) { ok -> toast = if (ok) msgRestored else msgRestoreFail }
            restoreUri = null
        }
    }

    if (wipeStep > 0) AlertDialog(
        onDismissRequest = { wipeStep = 0 },
        title = { Text(stringResource(if (wipeStep == 1) R.string.wipe_q1 else R.string.wipe_q2)) },
        text = { Text(stringResource(if (wipeStep == 1) R.string.wipe_text1 else R.string.wipe_text2)) },
        confirmButton = { TextButton({
            if (wipeStep == 1) wipeStep = 2 else {
                wipeStep = 0
                vm.wipe { ctx.findActivity()?.recreate() }
            }
        }) { Text(stringResource(if (wipeStep == 1) R.string.next else R.string.wipe_confirm), color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton({ wipeStep = 0 }) { Text(stringResource(R.string.cancel)) } },
    )

    toast?.let { msg ->
        AlertDialog(onDismissRequest = { toast = null }, text = { Text(msg) }, confirmButton = { TextButton({ toast = null }) { Text(stringResource(R.string.ok)) } })
    }
}

@Composable
fun PasswordDialog(title: String, text: String, confirm: Boolean, onDismiss: () -> Unit, onOk: (CharArray) -> Unit) {
    var pw by remember { mutableStateOf("") }
    var pw2 by remember { mutableStateOf("") }
    val valid = pw.length >= 10 && (!confirm || pw == pw2)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(pw, { pw = it }, label = { Text(stringResource(R.string.password)) }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                if (confirm) OutlinedTextField(pw2, { pw2 = it }, label = { Text(stringResource(R.string.password_repeat)) }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                Text(stringResource(R.string.password_rule), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton({ onOk(pw.toCharArray()); pw = ""; pw2 = "" }, enabled = valid) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** "Letzte Sicherung: …" für den Bereich Daten. */
@Composable
private fun backupStatus(s: AppSettings): String =
    if (s.lastBackupAt == 0L) stringResource(R.string.backup_never)
    else stringResource(R.string.backup_last, java.time.Instant.ofEpochMilli(s.lastBackupAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
        .format(java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM)))

/** Sanfter Hinweis in der Übersicht, wenn es Einträge gibt, aber seit 30 Tagen keine Sicherung. */
@Composable
private fun backupHint(s: AppSettings): String? {
    val month = 30L * 24 * 60 * 60 * 1000
    val due = s.lastEntryAt > 0 && System.currentTimeMillis() - s.lastBackupAt > month
    return if (due) stringResource(R.string.backup_due) else null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SexSelector(value: app.ruhepol.data.Sex, onChange: (app.ruhepol.data.Sex) -> Unit) {
    val opts = listOf(app.ruhepol.data.Sex.FEMALE to R.string.sex_female, app.ruhepol.data.Sex.MALE to R.string.sex_male, app.ruhepol.data.Sex.DIVERSE to R.string.sex_diverse)
    PillFlow {
        opts.forEach { (v, l) -> Pill(stringResource(l), value == v, { onChange(v) }) }
    }
}
