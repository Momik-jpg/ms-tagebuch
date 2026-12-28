package app.ruhepol.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class InjectionTest {
    private fun day(s: String) = LocalDate.parse(s)
    private val kesimpta = Medication(name = "Kesimpta (Ofatumumab)", dose = "20 mg · Spritze unter die Haut", schedule = "1× pro Monat", start = "2026-01-15")

    @Test fun recognisesInjections() {
        assertTrue(kesimpta.isInjection())
        assertTrue(Medication(name = "Kesimpta").isInjection())                       // nur Markenname
        assertTrue(Medication(name = "Mein Mittel", dose = "Fertigspritze").isInjection())
        assertTrue(Medication(name = "Migräne Pen").isInjection())
        assertFalse(Medication(name = "Tecfidera (Dimethylfumarat)", dose = "240 mg · Kapsel").isInjection())
        assertFalse(Medication(name = "Ocrevus (Ocrelizumab)", dose = "600 mg · Infusion").isInjection())
        assertFalse(Medication(name = "Penicillin").isInjection())
    }

    private val today = day("2026-12-10")
    private fun planned(date: String, entries: List<Entry> = emptyList(), meds: List<Medication> = listOf(kesimpta)) =
        injectionsPlanned(day(date), entries, meds, today)

    @Test fun monthlyShotIsOnlyPlannedAndNeverInThePast() {
        assertEquals(listOf(kesimpta), planned("2026-12-15"))
        assertTrue(planned("2026-12-16").isEmpty())
        assertTrue(planned("2026-11-15").isEmpty())   // vergangen und nicht eingetragen
        assertTrue(injectionsTaken(emptyList(), listOf(kesimpta)).isEmpty())
    }

    @Test fun onlyWhatWasEnteredCountsAsTaken() {
        val meds = listOf(kesimpta)
        val missed = Entry(medsMissed = listOf(kesimpta.label()))
        assertTrue(planned("2026-12-15", listOf(missed)).isEmpty())
        assertTrue(injectionsTaken(listOf(missed), meds).isEmpty())
        val taken = Entry(medsTaken = listOf(kesimpta.label()))
        assertEquals(meds, injectionsTaken(listOf(taken), meds))
        assertTrue(planned("2026-12-15", listOf(taken)).isEmpty())
        // Früher automatisch Eingetragenes bleibt erhalten
        assertEquals(meds, injectionsTaken(listOf(Entry(medsPlan = listOf(kesimpta.label()))), meds))
    }

    @Test fun dailyShotsAndTabletsGetNoSymbol() {
        val copaxone = Medication(name = "Copaxone 20 mg (Glatirameracetat)", dose = "20 mg · Spritze unter die Haut", schedule = "1× täglich")
        val tablet = Medication(name = "Aubagio (Teriflunomid)", schedule = "1× täglich")
        assertTrue(planned("2026-12-15", meds = listOf(copaxone, tablet)).isEmpty())
        assertTrue(injectionsTaken(listOf(Entry(medsTaken = listOf(copaxone.label()))), listOf(copaxone, tablet)).isEmpty())
    }
}
