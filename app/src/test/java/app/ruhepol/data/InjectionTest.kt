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

    @Test fun monthlyShotOnPlannedDayOnly() {
        val meds = listOf(kesimpta)
        assertEquals(listOf(kesimpta), injectionsOn(day("2026-12-15"), emptyList(), meds))
        assertTrue(injectionsOn(day("2026-12-16"), emptyList(), meds).isEmpty())
        assertTrue(injectionsOn(day("2026-01-14"), emptyList(), meds).isEmpty())   // vor dem Start
    }

    @Test fun missedHidesAndTakenShows() {
        val meds = listOf(kesimpta)
        val missed = Entry(medsMissed = listOf(kesimpta.label()))
        assertTrue(injectionsOn(day("2026-12-15"), listOf(missed), meds).isEmpty())
        val takenLater = Entry(medsTaken = listOf(kesimpta.label()))
        assertEquals(listOf(kesimpta), injectionsOn(day("2026-12-17"), listOf(takenLater), meds))
    }

    @Test fun dailyShotsAndTabletsGetNoSymbol() {
        val copaxone = Medication(name = "Copaxone 20 mg (Glatirameracetat)", dose = "20 mg · Spritze unter die Haut", schedule = "1× täglich")
        val tablet = Medication(name = "Aubagio (Teriflunomid)", schedule = "1× täglich")
        assertTrue(injectionsOn(day("2026-12-15"), emptyList(), listOf(copaxone, tablet)).isEmpty())
    }
}
