package app.ruhepol.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * Rhythmus eines Medikaments, aus dem Text "Wie oft" gelesen (DE/EN/FR/IT).
 * Tägliches steht damit automatisch am Tag, Selteneres wird nur als geplant angezeigt.
 */
data class MedSchedule(val unit: Step, val every: Int = 1, val times: Int = 1) {
    enum class Step { DAY, WEEK, MONTH }

    val isDaily get() = unit == Step.DAY && every == 1

    /** Ist das Medikament an diesem Tag dran? Ohne Startdatum lässt sich das nur für tägliche Medikamente sagen. */
    fun dueOn(date: LocalDate, start: LocalDate?): Boolean {
        if (start == null) return isDaily
        if (date.isBefore(start)) return false
        val days = ChronoUnit.DAYS.between(start, date)
        return when (unit) {
            Step.DAY -> days % every == 0L
            // Mehrmals pro Woche: gleichmässig verteilt ab dem Starttag, z. B. 3× = Mo/Mi/Fr
            Step.WEEK -> if (times > 1) (0 until times).any { days % 7 == (it * 7 / times).toLong() } else days % (7L * every) == 0L
            Step.MONTH -> {
                val months = ChronoUnit.MONTHS.between(YearMonth.from(start), YearMonth.from(date))
                // Start am 31.: in kürzeren Monaten der letzte Tag
                months % every == 0L && date.dayOfMonth == minOf(start.dayOfMonth, date.lengthOfMonth())
            }
        }
    }

    companion object {
        private val ON_DEMAND = listOf("bedarf", "as needed", "si besoin", "al bisogno", "schub", "relapse", "poussée", "ricaduta")
        private val UNCLEAR = listOf("verordnung", "prescribed", "prescription", "prescrizione")
        private val MONTH = listOf("monat", "month", "mois", "mese", "mesi", "mensuel", "mensile")
        private val YEAR = listOf("jahr", "jähr", "year", "par an", "annuel", "anno", "annual")
        private val WEEK = listOf(
            "woche", "wöch", "week", "semaine", "hebdo", "settiman",
            "montag", "dienstag", "mittwoch", "donnerstag", "freitag", "samstag", "sonntag",
            "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday",
            "lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi", "dimanche",
            "lunedì", "martedì", "mercoledì", "giovedì", "venerdì", "sabato", "domenica",
        )
        private val OTHER_DAY = listOf("zweiten tag", "every other day", "un jour sur deux", "giorni alterni")
        private val INTERVAL = Regex("(?:alle|every|tous les|toutes les|ogni|jeden|jede)\\s*(\\d+)")
        private val TIMES = Regex("(\\d+)\\s*(?:×|x|mal|times|fois|volte)")

        /** "Bei Bedarf" und Schubtherapie laufen nicht nach Plan. */
        fun isOnDemand(schedule: String): Boolean = schedule.lowercase().let { s -> ON_DEMAND.any { s.contains(it) } }

        /** null = kein fester Rhythmus erkennbar (leer, bei Bedarf, nach Verordnung). */
        fun parse(schedule: String): MedSchedule? {
            val s = schedule.lowercase().trim()
            fun has(l: List<String>) = l.any { s.contains(it) }
            if (s.isEmpty() || isOnDemand(s) || has(UNCLEAR)) return null
            val interval = INTERVAL.find(s)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(1, 366)
            val every = interval ?: 1
            return when {
                has(OTHER_DAY) -> MedSchedule(Step.DAY, 2)
                s.contains("halbjähr") -> MedSchedule(Step.MONTH, 6)
                s.contains("quartal") || s.contains("vierteljähr") || s.contains("trimest") -> MedSchedule(Step.MONTH, 3)
                has(MONTH) -> MedSchedule(Step.MONTH, every)
                has(WEEK) -> {
                    val times = if (interval != null) 1 else when {
                        s.contains("twice") || s.contains("zweimal") -> 2
                        s.contains("dreimal") -> 3
                        else -> TIMES.find(s)?.groupValues?.get(1)?.toIntOrNull() ?: 1
                    }
                    if (times >= 7) MedSchedule(Step.DAY) else MedSchedule(Step.WEEK, every, times.coerceAtLeast(1))
                }
                has(YEAR) -> MedSchedule(Step.MONTH, 12 * every.coerceAtMost(10))
                else -> MedSchedule(Step.DAY, every)   // "2× täglich", aber auch "morgens"
            }
        }
    }
}

/** Was laut Plan an diesem Tag dran ist. */
fun List<Medication>.dueOn(date: LocalDate): List<Medication> = filter { it.active && it.dueOn(date) }

/** Automatisch eingetragen wird nur, was jeden Tag genommen wird. Alles Seltenere (z. B. Monatsspritze) erst beim Antippen. */
private fun List<Medication>.automaticOn(date: LocalDate): List<Medication> = dueOn(date).filter { it.isDaily() }

/** Zu welchem Medikament gehört ein Text aus einem Eintrag? Der längste passende Name gewinnt ("Dafalgan Forte" ist nicht "Dafalgan"). */
fun List<Medication>.ownerOf(text: String): Medication? = filter { it.matches(text) }.maxByOrNull { it.name.length }

/** Medikamente, die in diesen Texten nicht vorkommen. */
fun List<Medication>.notIn(texts: List<String>, all: List<Medication>): List<Medication> {
    val known = texts.mapNotNull { all.ownerOf(it)?.name }.toSet()
    return filterNot { it.name in known }
}

/**
 * Plan für einen Eintrag: was schon im Eintrag steht, bleibt (auch wenn das Medikament später geändert wurde),
 * neu dazu kommt, was täglich genommen wird.
 */
fun plannedLabels(stored: List<String>, meds: List<Medication>, date: LocalDate): List<String> =
    stored + meds.automaticOn(date).notIn(stored, meds).map { it.label() }

private fun List<Entry>.medTexts() = flatMap { it.medsPlan + it.medsTaken + it.medsMissed }

/** Tägliche Medikamente, die in keinem Eintrag dieses Tages vorkommen. */
fun uncoveredMeds(dayEntries: List<Entry>, meds: List<Medication>, date: LocalDate): List<Medication> =
    meds.automaticOn(date).notIn(dayEntries.medTexts(), meds)

/** Nicht tägliche Medikamente, die an diesem Tag geplant, aber noch nicht eingetragen sind. */
fun plannedMeds(dayEntries: List<Entry>, meds: List<Medication>, date: LocalDate): List<Medication> =
    meds.dueOn(date).filterNot { it.isDaily() }.notIn(dayEntries.medTexts(), meds)

/** Spritzen fürs Kalendersymbol. Tägliche nicht, sonst stünde das Symbol überall. */
private fun List<Medication>.shots() = filter { it.isInjection() && !it.isDaily() }

/** An diesem Tag als genommen eingetragen. */
fun injectionsTaken(dayEntries: List<Entry>, meds: List<Medication>): List<Medication> {
    val taken = dayEntries.flatMap { it.allTaken() }.mapNotNull { meds.ownerOf(it)?.name }.toSet()
    return meds.shots().filter { it.name in taken }
}

/** Ab heute geplant und noch nicht eingetragen. Vergangene Tage zeigen nur, was wirklich eingetragen wurde. */
fun injectionsPlanned(date: LocalDate, dayEntries: List<Entry>, meds: List<Medication>, today: LocalDate): List<Medication> =
    if (date.isBefore(today)) emptyList() else plannedMeds(dayEntries, meds, date).shots()
