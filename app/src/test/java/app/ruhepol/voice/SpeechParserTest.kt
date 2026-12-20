package app.ruhepol.voice

import app.ruhepol.data.Side
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechParserTest {
    @Test fun germanSentence() {
        val r = SpeechParser.parse("Heute starkes Kribbeln im linken Bein und Kopfschmerzen 7 von 10 seit 3 Stunden. Ich habe 5 Stunden geschlafen, viel Stress.")
        val tingling = r.symptoms.first { it.key == "tingling" }
        assertEquals(3, tingling.intensity)
        assertEquals(Side.LEFT, tingling.side)
        assertNotNull(r.headache)
        assertEquals(7, r.headache!!.pain)
        assertEquals(3f, r.headache!!.durationHours)
        assertEquals(5f, r.sleepHours)
        assertTrue("stress" in r.triggers)
    }

    @Test fun negationIsRespected() {
        val r = SpeechParser.parse("Kein Schwindel, aber ich bin sehr müde")
        assertFalse(r.symptoms.any { it.key == "dizziness" })
        assertEquals(5, r.fatigue)
    }

    @Test fun english() {
        val r = SpeechParser.parse("I feel bad today, slight numbness in my right hand and blurred vision. It was a hot day.")
        assertEquals(2, r.wellbeing)
        val numb = r.symptoms.first { it.key == "numbness" }
        assertEquals(1, numb.intensity)
        assertEquals(Side.RIGHT, numb.side)
        assertTrue(r.symptoms.any { it.key == "blurred" })
        assertTrue("heat" in r.triggers)
    }

    @Test fun frenchAndItalian() {
        val fr = SpeechParser.parse("J'ai une migraine forte avec aura et nausée, j'ai pris de l'ibuprofène")
        assertNotNull(fr.headache)
        assertTrue(fr.headache!!.aura)
        assertTrue(fr.headache!!.nausea)
        assertTrue(fr.headache!!.acuteMed.startsWith("Ibuprof"))
        val it = SpeechParser.parse("Oggi mi sento molto male, ho vertigini e formicolio")
        assertEquals(1, it.wellbeing)
        assertTrue(it.symptoms.any { s -> s.key == "dizziness" })
        assertTrue(it.symptoms.any { s -> s.key == "tingling" })
    }

    @Test fun relapse() {
        assertTrue(SpeechParser.parse("Ich glaube, ich habe einen Schub").relapse)
        assertFalse(SpeechParser.parse("Kein Schub").relapse)
    }
}
