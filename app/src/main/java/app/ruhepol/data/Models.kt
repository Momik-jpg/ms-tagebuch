package app.ruhepol.data

import androidx.annotation.StringRes
import app.ruhepol.R
import java.time.LocalDate
import java.time.LocalDateTime

/** Intensität: 1 = leicht, 2 = mittel, 3 = stark */
data class SymptomEntry(
    val key: String,
    val intensity: Int = 2,
    val side: Side = Side.NONE,
)

enum class Side { NONE, LEFT, RIGHT, BOTH }

data class Headache(
    val pain: Int = 0,               // 0–10
    val location: String = "",       // links, rechts, beidseitig, Stirn, Nacken …
    val aura: Boolean = false,
    val nausea: Boolean = false,
    val lightSensitive: Boolean = false,
    val soundSensitive: Boolean = false,
    val durationHours: Float = 0f,
    val acuteMed: String = "",
    val medEffect: Int = 0,          // 0 = nicht angegeben, 1 = keine, 2 = etwas, 3 = gut
)

data class Entry(
    val id: Long = 0,
    val dateTime: LocalDateTime = LocalDateTime.now(),
    val wellbeing: Int = 0,          // 1–5, 0 = nicht angegeben
    val fatigue: Int = 0,            // 1–5
    val sleepHours: Float = 0f,
    val sleepQuality: Int = 0,       // 1–5
    val symptoms: List<SymptomEntry> = emptyList(),
    val headache: Headache? = null,
    val triggers: List<String> = emptyList(),
    /** Zusätzlich genommen (angetippt). */
    val medsTaken: List<String> = emptyList(),
    /** Laut Plan an diesem Tag dran, automatisch eingetragen. */
    val medsPlan: List<String> = emptyList(),
    /** Regelmässige Medikamente, die an diesem Tag ausgelassen wurden (sonst gelten sie als genommen). */
    val medsMissed: List<String> = emptyList(),
    val relapse: Boolean = false,
    val note: String = "",
    val voiceTranscript: String = "",
    /** Geräteübergreifende Kennung für den Abgleich (zufällig, ohne Personenbezug). */
    val uid: String = "",
    /** Letzte Änderung (Millisekunden), entscheidet beim Abgleich. */
    val updated: Long = 0,
) {
    val date: LocalDate get() = dateTime.toLocalDate()

    /** Nichts angegeben: so ein Eintrag wird nicht gespeichert. */
    fun isEmpty(): Boolean = wellbeing == 0 && fatigue == 0 && sleepHours == 0f && symptoms.isEmpty() && headache == null &&
        triggers.isEmpty() && medsTaken.isEmpty() && medsMissed.isEmpty() && !relapse && note.isBlank()

    /** Alles, was genommen wurde: Plan und Zusätzliches, ohne Ausgelassenes. */
    fun allTaken(): List<String> = (medsPlan + medsTaken).distinct() - medsMissed.toSet()

    /** Stärke von Kopfschmerz/Migräne (1–3), null = kein Kopfweh. */
    fun headacheLevel(): Int? {
        val sym = symptoms.filter { it.key == "headache" || it.key == "migraine" }.maxOfOrNull { it.intensity }
        val pain = headache?.pain ?: 0
        return when { pain >= 7 -> 3; pain >= 4 -> 2; pain > 0 -> 1; else -> sym }
    }

    /** Macht widersprüchliche Angaben stimmig, bevor gespeichert wird. */
    fun consistent(): Entry {
        val hasHeadSym = symptoms.any { it.key == "headache" || it.key == "migraine" }
        val h = headache?.let { if (it.acuteMed.isBlank()) it.copy(medEffect = 0) else it }
            ?.takeIf { hasHeadSym || it.pain > 0 }
        val syms = if (h != null && h.pain > 0 && !hasHeadSym) symptoms + SymptomEntry("headache", if (h.pain >= 7) 3 else if (h.pain >= 4) 2 else 1) else symptoms
        return copy(
            headache = h,
            symptoms = syms,
            sleepQuality = if (sleepHours <= 0f) 0 else sleepQuality,
        )
    }

    /** 0 = gut, 3 = stark belastet. Für Kalender- und Jahresfarben. */
    fun burden(): Int {
        val maxSym = symptoms.maxOfOrNull { it.intensity } ?: 0
        val headacheLevel = headache?.let { h -> when { h.pain >= 7 -> 3; h.pain >= 4 -> 2; h.pain > 0 -> 1; else -> 0 } } ?: 0
        val wb = when (wellbeing) { 1 -> 3; 2 -> 2; 3 -> 1; else -> 0 }
        val base = maxOf(maxSym, headacheLevel, wb)
        return if (relapse) 3 else base
    }
}

/** Erkennt selbst eingetragene Spritzen (DE/EN/FR/IT), z. B. "Fertigspritze", "Pen", "s.c.". */
private val INJECTION_WORDS = Regex("spritze|injekt|inject|iniez|siringa|seringue|subkutan|\\bpen\\b|\\bs\\.c\\.|\\bi\\.m\\.")

data class Medication(
    val id: Long = 0,
    val name: String,
    val dose: String = "",
    val schedule: String = "",
    val active: Boolean = true,
    /** Wie viel pro Einnahme, z. B. "1" oder "½" (Stück/Spritze). */
    val amount: String = "",
    /** Täglich: seit wann. Sonst: ein Tag, an dem es dran ist (ISO-Datum, leer = unbekannt). */
    val start: String = "",
    val uid: String = "",
    val updated: Long = 0,
) {
    /** Nach festem Plan (z. B. 2× täglich, alle 6 Monate): zählt automatisch als genommen. "Bei Bedarf" und Schubtherapie nicht. */
    fun isRegular(): Boolean = schedule.isNotBlank() && !MedSchedule.isOnDemand(schedule)

    fun startDate(): LocalDate? = runCatching { LocalDate.parse(start) }.getOrNull()

    fun dueOn(date: LocalDate): Boolean = MedSchedule.parse(schedule)?.dueOn(date, startDate()) == true

    /** Wöchentlich, monatlich usw.: ohne Datum weiss die App nicht, an welchem Tag es dran ist. */
    fun needsStart(): Boolean = MedSchedule.parse(schedule)?.isDaily == false && startDate() == null

    /** Wird jeden Tag genommen; nur das trägt die App von selbst ein. */
    fun isDaily(): Boolean = MedSchedule.parse(schedule)?.isDaily == true

    /** Gehört dieser Text aus einem Eintrag zu diesem Medikament (auch mit früherer Dosis)? */
    fun matches(text: String): Boolean = text == name || text.startsWith("$name ")

    /**
     * Wird gespritzt (Pen/Fertigspritze)? Aus der Medikamentenliste über die Form,
     * sonst an Wörtern wie "Spritze" in Name oder Stärke (die Form steht dort mit drin).
     */
    fun isInjection(): Boolean {
        MsDrugs.all.firstOrNull { it.name == name || it.brand == name }?.let {
            return it.form == DrugForm.INJECTION_SC || it.form == DrugForm.INJECTION_IM
        }
        return INJECTION_WORDS.containsMatchIn("$name $dose".lowercase())
    }

    /** Text, wie das Medikament im Tagebuch erscheint. */
    fun label(): String = listOf(name, dose).filter { it.isNotBlank() }.joinToString(" ")

    /** Kurzbeschreibung für Listen: "1 × 250 mg · 2× täglich". */
    fun summary(): String = listOf(
        listOf(amount.takeIf { it.isNotBlank() }?.let { "$it ×" }, dose.ifBlank { null }).filterNotNull().joinToString(" "),
        schedule,
    ).filter { it.isNotBlank() }.joinToString(" · ")
}

enum class SymptomCategory(@StringRes val label: Int) {
    SENSATION(R.string.cat_sensation),
    MOVEMENT(R.string.cat_movement),
    VISION(R.string.cat_vision),
    HEAD(R.string.cat_head),
    MIND(R.string.cat_mind),
    BODY(R.string.cat_body),
    CONSCIOUSNESS(R.string.cat_consciousness),
}

data class SymptomDef(
    val key: String,
    @StringRes val label: Int,
    val category: SymptomCategory,
    val hasSide: Boolean = false,
)

object Catalog {
    val symptoms = listOf(
        SymptomDef("fatigue", R.string.sym_fatigue, SymptomCategory.BODY),
        SymptomDef("tingling", R.string.sym_tingling, SymptomCategory.SENSATION, true),
        SymptomDef("numbness", R.string.sym_numbness, SymptomCategory.SENSATION, true),
        SymptomDef("arm_pain", R.string.sym_arm_pain, SymptomCategory.SENSATION, true),
        SymptomDef("leg_pain", R.string.sym_leg_pain, SymptomCategory.SENSATION, true),
        SymptomDef("back_pain", R.string.sym_back_pain, SymptomCategory.SENSATION),
        SymptomDef("pain", R.string.sym_pain, SymptomCategory.SENSATION, true),
        SymptomDef("nerve_pain", R.string.sym_nerve_pain, SymptomCategory.SENSATION, true),
        SymptomDef("lhermitte", R.string.sym_lhermitte, SymptomCategory.SENSATION),
        SymptomDef("heat", R.string.sym_heat, SymptomCategory.SENSATION),
        SymptomDef("weakness", R.string.sym_weakness, SymptomCategory.MOVEMENT, true),
        SymptomDef("spasticity", R.string.sym_spasticity, SymptomCategory.MOVEMENT, true),
        SymptomDef("balance", R.string.sym_balance, SymptomCategory.MOVEMENT),
        SymptomDef("gait", R.string.sym_gait, SymptomCategory.MOVEMENT),
        SymptomDef("tremor", R.string.sym_tremor, SymptomCategory.MOVEMENT, true),
        SymptomDef("dizziness", R.string.sym_dizziness, SymptomCategory.MOVEMENT),
        SymptomDef("speech", R.string.sym_speech, SymptomCategory.MOVEMENT),
        SymptomDef("swallowing", R.string.sym_swallowing, SymptomCategory.MOVEMENT),
        SymptomDef("blurred", R.string.sym_blurred, SymptomCategory.VISION, true),
        SymptomDef("double", R.string.sym_double, SymptomCategory.VISION),
        SymptomDef("eye_pain", R.string.sym_eye_pain, SymptomCategory.VISION, true),
        SymptomDef("headache", R.string.sym_headache, SymptomCategory.HEAD),
        SymptomDef("migraine", R.string.sym_migraine, SymptomCategory.HEAD),
        SymptomDef("nausea", R.string.sym_nausea, SymptomCategory.HEAD),
        SymptomDef("light", R.string.sym_light, SymptomCategory.HEAD),
        SymptomDef("concentration", R.string.sym_concentration, SymptomCategory.MIND),
        SymptomDef("memory", R.string.sym_memory, SymptomCategory.MIND),
        SymptomDef("mood", R.string.sym_mood, SymptomCategory.MIND),
        SymptomDef("anxiety", R.string.sym_anxiety, SymptomCategory.MIND),
        SymptomDef("sleep", R.string.sym_sleep, SymptomCategory.MIND),
        SymptomDef("bladder", R.string.sym_bladder, SymptomCategory.BODY),
        SymptomDef("bowel", R.string.sym_bowel, SymptomCategory.BODY),
        SymptomDef("sexual", R.string.sym_sexual, SymptomCategory.BODY),
        SymptomDef("absence", R.string.sym_absence, SymptomCategory.CONSCIOUSNESS),
        SymptomDef("presyncope", R.string.sym_presyncope, SymptomCategory.CONSCIOUSNESS),
        SymptomDef("syncope", R.string.sym_syncope, SymptomCategory.CONSCIOUSNESS),
        SymptomDef("seizure", R.string.sym_seizure, SymptomCategory.CONSCIOUSNESS),
    )
    val symptomByKey = symptoms.associateBy { it.key }

    data class TriggerDef(val key: String, @StringRes val label: Int)
    val triggers = listOf(
        TriggerDef("heat", R.string.trg_heat),
        TriggerDef("stress", R.string.trg_stress),
        TriggerDef("little_sleep", R.string.trg_little_sleep),
        TriggerDef("infection", R.string.trg_infection),
        TriggerDef("exertion", R.string.trg_exertion),
        TriggerDef("weather", R.string.trg_weather),
        TriggerDef("screen", R.string.trg_screen),
        TriggerDef("meal", R.string.trg_meal),
        TriggerDef("alcohol", R.string.trg_alcohol),
        TriggerDef("cycle", R.string.trg_cycle),
        TriggerDef("noise", R.string.trg_noise),
        TriggerDef("dehydration", R.string.trg_dehydration),
        TriggerDef("medication", R.string.trg_medication),
    )
    val triggerByKey = triggers.associateBy { it.key }
}
