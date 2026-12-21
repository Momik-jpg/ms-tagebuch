package app.ruhepol.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK, CAT, CAT_DARK;
    val isCat get() = this == CAT || this == CAT_DARK }

/** Nur dafür, passende Auswahl zu zeigen (z. B. Periode). Freiwillig. */
enum class Sex { UNSET, FEMALE, MALE, DIVERSE }

/** Erinnerungszeiten über den Tag. Die Nacht-Erinnerung kommt nur, wenn das Handy gerade benutzt wird. */
enum class ReminderSlot(val key: String, val defaultMinutes: Int) {
    MORNING("m", 7 * 60), NOON("n", 12 * 60), EVENING("e", 18 * 60), NIGHT("x", 22 * 60);
}

data class AppSettings(
    val onboarded: Boolean = false,
    val consentVersion: Int = 0,
    val theme: ThemeMode = ThemeMode.CAT,
    val calmMode: Boolean = false,
    val largeText: Boolean = false,
    val appLock: Boolean = false,
    val reminderEnabled: Boolean = true,
    val slotOn: Map<ReminderSlot, Boolean> = ReminderSlot.entries.associateWith { true },
    val slotMinutes: Map<ReminderSlot, Int> = ReminderSlot.entries.associateWith { it.defaultMinutes },
    val reminderOnlyIfMissing: Boolean = true,
    val medReminderEnabled: Boolean = false,
    val medReminderHour: Int = 8,
    val medReminderMinute: Int = 0,
    val showHeadache: Boolean = true,
    val lastEntryDay: String = "",
    val lastEntryAt: Long = 0L,
    /** Zeitpunkt der letzten verschlüsselten Sicherung (0 = noch nie). */
    val lastBackupAt: Long = 0L,
    /** Symptome und Auslöser, die man in der Auswahl nicht sehen möchte. */
    val hiddenSymptoms: Set<String> = emptySet(),
    val hiddenTriggers: Set<String> = emptySet(),
    val sex: Sex = Sex.UNSET,
    /** Screenshots sind aus Datenschutzgründen standardmässig gesperrt. */
    val allowScreenshots: Boolean = false,
    val highContrast: Boolean = false,
    val readBack: Boolean = false,
    val tutorialSeen: Boolean = false,
) {
    /** Auslöser, die für diese Person in Frage kommen. */
    fun triggerApplies(key: String) = !(key == "cycle" && sex == Sex.MALE)
    fun isOn(slot: ReminderSlot) = slotOn[slot] ?: true
    fun minutes(slot: ReminderSlot) = slotMinutes[slot] ?: slot.defaultMinutes
}

// Nur Einstellungen – keine Gesundheitsdaten. Diese liegen ausschliesslich in der verschlüsselten DB.
private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsStore(private val context: Context) {
    private object K {
        val onboarded = booleanPreferencesKey("onboarded")
        val consent = intPreferencesKey("consent_version")
        val theme = stringPreferencesKey("theme")
        val calm = booleanPreferencesKey("calm")
        val large = booleanPreferencesKey("large_text")
        val lock = booleanPreferencesKey("app_lock")
        val rem = booleanPreferencesKey("rem")
        fun slotOn(sl: ReminderSlot) = booleanPreferencesKey("slot_on_${sl.key}")
        fun slotMin(sl: ReminderSlot) = intPreferencesKey("slot_min_${sl.key}")
        val lastAt = androidx.datastore.preferences.core.longPreferencesKey("last_at")
        val lastBackup = androidx.datastore.preferences.core.longPreferencesKey("last_backup")
        val hiddenSym = androidx.datastore.preferences.core.stringSetPreferencesKey("hidden_sym")
        val hiddenTrg = androidx.datastore.preferences.core.stringSetPreferencesKey("hidden_trg")
        val sex = stringPreferencesKey("sex")
        val shots = booleanPreferencesKey("allow_screenshots")
        val hc = booleanPreferencesKey("high_contrast")
        val readBack = booleanPreferencesKey("read_back")
        val tutorial = booleanPreferencesKey("tutorial_seen_2")
        val remMissing = booleanPreferencesKey("rem_missing")
        val med = booleanPreferencesKey("med_rem")
        val medH = intPreferencesKey("med_h")
        val medM = intPreferencesKey("med_m")
        val headache = booleanPreferencesKey("show_headache")
        val lastDay = stringPreferencesKey("last_day")
    }

    val flow: Flow<AppSettings> = context.dataStore.data.map { it.toSettings() }

    suspend fun current(): AppSettings = flow.first()

    private fun Preferences.toSettings() = AppSettings(
        onboarded = this[K.onboarded] ?: false,
        consentVersion = this[K.consent] ?: 0,
        theme = runCatching { ThemeMode.valueOf(this[K.theme] ?: "CAT") }.getOrDefault(ThemeMode.SYSTEM),
        calmMode = this[K.calm] ?: false,
        largeText = this[K.large] ?: false,
        appLock = this[K.lock] ?: false,
        reminderEnabled = this[K.rem] ?: true,
        slotOn = ReminderSlot.entries.associateWith { this[K.slotOn(it)] ?: true },
        slotMinutes = ReminderSlot.entries.associateWith { this[K.slotMin(it)] ?: it.defaultMinutes },
        reminderOnlyIfMissing = this[K.remMissing] ?: true,
        medReminderEnabled = this[K.med] ?: false,
        medReminderHour = this[K.medH] ?: 8,
        medReminderMinute = this[K.medM] ?: 0,
        showHeadache = this[K.headache] ?: true,
        lastEntryDay = this[K.lastDay] ?: "",
        lastEntryAt = this[K.lastAt] ?: 0L,
        lastBackupAt = this[K.lastBackup] ?: 0L,
        hiddenSymptoms = this[K.hiddenSym] ?: emptySet(),
        hiddenTriggers = this[K.hiddenTrg] ?: emptySet(),
        sex = runCatching { Sex.valueOf(this[K.sex] ?: "UNSET") }.getOrDefault(Sex.UNSET),
        allowScreenshots = this[K.shots] ?: false,
        highContrast = this[K.hc] ?: false,
        readBack = this[K.readBack] ?: false,
        tutorialSeen = this[K.tutorial] ?: false,
    )

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.dataStore.edit { p ->
            val s = transform(p.toSettings())
            p[K.onboarded] = s.onboarded
            p[K.consent] = s.consentVersion
            p[K.theme] = s.theme.name
            p[K.calm] = s.calmMode
            p[K.large] = s.largeText
            p[K.lock] = s.appLock
            p[K.rem] = s.reminderEnabled
            ReminderSlot.entries.forEach { sl -> p[K.slotOn(sl)] = s.isOn(sl); p[K.slotMin(sl)] = s.minutes(sl) }
            p[K.lastAt] = s.lastEntryAt
            p[K.lastBackup] = s.lastBackupAt
            p[K.hiddenSym] = s.hiddenSymptoms
            p[K.hiddenTrg] = s.hiddenTriggers
            p[K.sex] = s.sex.name
            p[K.shots] = s.allowScreenshots
            p[K.hc] = s.highContrast
            p[K.readBack] = s.readBack
            p[K.tutorial] = s.tutorialSeen
            p[K.remMissing] = s.reminderOnlyIfMissing
            p[K.med] = s.medReminderEnabled
            p[K.medH] = s.medReminderHour
            p[K.medM] = s.medReminderMinute
            p[K.headache] = s.showHeadache
            p[K.lastDay] = s.lastEntryDay
        }
    }

    suspend fun clear() { context.dataStore.edit { it.clear() } }
}
