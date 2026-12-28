package app.ruhepol.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class MedScheduleTest {
    private val d = MedSchedule.Step.DAY
    private val w = MedSchedule.Step.WEEK
    private val m = MedSchedule.Step.MONTH
    private fun day(s: String) = LocalDate.parse(s)

    @Test fun readsAllBuiltInTextsInFourLanguages() {
        val expected = mapOf(
            MedSchedule(d) to listOf("1× täglich", "2× täglich", "3× täglich", "once a day", "twice a day", "3 times a day", "1× par jour", "3× al giorno", "morgens"),
            MedSchedule(d, 2) to listOf("jeden 2. Tag", "every other day", "un jour sur deux", "a giorni alterni"),
            MedSchedule(w, 1, 3) to listOf("3× pro Woche", "3 times a week", "3× par semaine", "3× a settimana"),
            MedSchedule(w) to listOf("1× pro Woche", "once a week", "1× par semaine", "1× a settimana", "jeden Montag"),
            MedSchedule(w, 2) to listOf("alle 2 Wochen", "every 2 weeks", "toutes les 2 semaines", "ogni 2 settimane"),
            MedSchedule(w, 4) to listOf("alle 4 Wochen", "every 4 weeks"),
            MedSchedule(m) to listOf("1× pro Monat", "once a month", "1× par mois", "1× al mese", "monatlich"),
            MedSchedule(m, 6) to listOf("alle 6 Monate", "every 6 months", "tous les 6 mois", "ogni 6 mesi"),
            MedSchedule(m, 12) to listOf("Behandlungsphase 1× pro Jahr", "course once a year", "cure 1× par an", "ciclo 1× all'anno"),
        )
        expected.forEach { (plan, texts) -> texts.forEach { assertEquals(it, plan, MedSchedule.parse(it)) } }
        listOf("", "bei Bedarf", "as needed", "si besoin", "al bisogno", "3–5 Tage beim Schub", "nach Verordnung", "selon prescription")
            .forEach { assertNull(it, MedSchedule.parse(it)) }
    }

    @Test fun monthlyIsDueOnSameDayAndLastDayOfShortMonths() {
        val s = MedSchedule(m)
        assertTrue(s.dueOn(day("2027-01-15"), day("2026-12-15")))
        assertFalse(s.dueOn(day("2027-01-16"), day("2026-12-15")))
        assertFalse(s.dueOn(day("2026-11-15"), day("2026-12-15")))
        assertTrue(s.dueOn(day("2027-02-28"), day("2026-12-31")))
        assertFalse(s.dueOn(day("2027-03-30"), day("2026-12-31")))
        assertTrue(MedSchedule(m, 6).dueOn(day("2027-06-15"), day("2026-12-15")))
        assertFalse(MedSchedule(m, 6).dueOn(day("2027-05-15"), day("2026-12-15")))
    }

    @Test fun weeklyPatterns() {
        val mon = day("2026-12-21")
        assertEquals(listOf(0, 2, 4, 7), (0..7).filter { MedSchedule(w, 1, 3).dueOn(mon.plusDays(it.toLong()), mon) })
        assertEquals(listOf(0, 14, 28), (0..28).filter { MedSchedule(w, 2).dueOn(mon.plusDays(it.toLong()), mon) })
    }

    @Test fun withoutDateOnlyDailyIsAutomatic() {
        assertTrue(MedSchedule(d).dueOn(day("2026-12-23"), null))
        assertFalse(MedSchedule(m).dueOn(day("2026-12-23"), null))
        assertTrue(Medication(name = "A", schedule = "1× pro Monat").needsStart())
        assertFalse(Medication(name = "A", schedule = "1× täglich").needsStart())
    }

    @Test fun planKeepsStoredLabelsAndAddsDueOnes() {
        val date = day("2026-12-23")
        val meds = listOf(
            Medication(name = "Keppra", dose = "1000 mg", schedule = "2× täglich"),
            Medication(name = "Vitamin D", schedule = "1× täglich"),
            Medication(name = "Ajovy", schedule = "1× pro Monat", start = "2026-11-23"),
            Medication(name = "Dafalgan", schedule = "bei Bedarf"),
            Medication(name = "Alt", schedule = "1× täglich", active = false),
        )
        assertEquals(listOf("Keppra 1000 mg", "Vitamin D"), plannedLabels(emptyList(), meds, date))
        // Dosis später geändert: der alte Eintrag behält seine Angabe, nichts steht doppelt
        assertEquals(listOf("Keppra 500 mg", "Vitamin D"), plannedLabels(listOf("Keppra 500 mg"), meds, date))
        // Schon gespeichertes Monatliches bleibt im alten Eintrag stehen
        assertEquals(listOf("Ajovy", "Keppra 1000 mg", "Vitamin D"), plannedLabels(listOf("Ajovy"), meds, date))
        val e = Entry(dateTime = LocalDateTime.parse("2026-12-23T08:00"), medsPlan = listOf("Keppra 500 mg"), medsMissed = listOf("Vitamin D"))
        assertTrue(uncoveredMeds(listOf(e), meds, date).isEmpty())
        // Monatliches ist nur geplant, bis es angetippt wird
        assertEquals(listOf("Ajovy"), plannedMeds(listOf(e), meds, date).map { it.name })
        assertTrue(plannedMeds(listOf(e.copy(medsTaken = listOf("Ajovy"))), meds, date).isEmpty())
    }

    @Test fun similarNamesAreNotMixedUp() {
        val meds = listOf(Medication(name = "Dafalgan", schedule = "1× täglich"), Medication(name = "Dafalgan Forte", schedule = "1× täglich"))
        assertEquals(listOf("Dafalgan Forte 1 g", "Dafalgan"), plannedLabels(listOf("Dafalgan Forte 1 g"), meds, day("2026-12-23")))
    }

    @Test fun takenIsPlanPlusExtraWithoutMissed() {
        val e = Entry(medsPlan = listOf("A", "B"), medsTaken = listOf("C", "A"), medsMissed = listOf("B"))
        assertEquals(listOf("A", "C"), e.allTaken())
        // Automatisch Eingetragenes allein macht noch keinen Eintrag
        assertTrue(Entry(medsPlan = listOf("A")).isEmpty())
    }

    @Test fun headacheLevel() {
        assertNull(Entry(symptoms = listOf(SymptomEntry("fatigue", 3))).headacheLevel())
        assertEquals(3, Entry(symptoms = listOf(SymptomEntry("migraine", 1)), headache = Headache(pain = 8)).headacheLevel())
        assertEquals(2, Entry(symptoms = listOf(SymptomEntry("headache", 2), SymptomEntry("fatigue", 3))).headacheLevel())
    }
}
