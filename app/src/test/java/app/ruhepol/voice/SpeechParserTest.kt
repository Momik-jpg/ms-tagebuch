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

    @Test fun colloquialHeadacheWithScaleInNextClause() {
        val r = SpeechParser.parse("Mein Kopf tat heute extrem weh, nachher extrem, also 10 von 10")
        assertNotNull(r.headache)
        assertEquals(10, r.headache!!.pain)
        assertTrue(r.symptoms.any { it.key == "headache" && it.intensity == 3 })
        assertFalse(r.symptoms.any { it.key == "pain" })
    }

    @Test fun colloquialWellbeing() {
        assertEquals(3, SpeechParser.parse("Es geht so, es hat schlimmere Tage").wellbeing)
        assertEquals(2, SpeechParser.parse("Heute war ein harter Tag").wellbeing)
        assertEquals(0, SpeechParser.parse("Ich bin super müde").wellbeing)
        assertEquals(4, SpeechParser.parse("Mir geht es eigentlich gut").wellbeing)
    }

    @Test fun consciousnessSymptoms() {
        val a = SpeechParser.parse("Ich war heute kurz weg und habe einen Moment vergessen")
        assertTrue(a.symptoms.any { it.key == "absence" })
        val p = SpeechParser.parse("Beim Aufstehen wurde mir schwarz vor Augen, fast ohnmächtig")
        assertTrue(p.symptoms.any { it.key == "presyncope" })
        assertFalse(p.symptoms.any { it.key == "syncope" })
        val s = SpeechParser.parse("Ich bin in der Küche umgekippt")
        assertTrue(s.symptoms.any { it.key == "syncope" })
        val e = SpeechParser.parse("Ich hatte heute morgen einen epileptischen Anfall")
        assertTrue(e.symptoms.any { it.key == "seizure" })
        val n = SpeechParser.parse("Keine Ohnmacht, kein Anfall")
        assertFalse(n.symptoms.any { it.key == "syncope" || it.key == "seizure" })
    }

    @Test fun spasticityAndStress() {
        val r = SpeechParser.parse("Starke Spastiken in den Beinen, viel Stress bei der Arbeit")
        assertTrue(r.symptoms.any { it.key == "spasticity" && it.intensity == 3 })
        assertTrue("stress" in r.triggers)
    }

    @Test fun limbPainWithSide() {
        val r = SpeechParser.parse("Mein linkes Bein tut weh und der Arm schmerzt auch")
        assertTrue(r.symptoms.any { it.key == "leg_pain" && it.side == app.ruhepol.data.Side.LEFT })
        assertTrue(r.symptoms.any { it.key == "arm_pain" })
        assertTrue(r.symptoms.none { it.key == "pain" })
        val en = SpeechParser.parse("my legs hurt a lot today")
        assertTrue(en.symptoms.any { it.key == "leg_pain" })
        val back = SpeechParser.parse("Rückenschmerzen seit dem Morgen")
        assertTrue(back.symptoms.any { it.key == "back_pain" })
    }
}
