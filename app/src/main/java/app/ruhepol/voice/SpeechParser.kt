package app.ruhepol.voice

import app.ruhepol.data.Headache
import app.ruhepol.data.Side
import app.ruhepol.data.SymptomEntry

/**
 * Wertet gesprochenen Text vollständig auf dem Gerät aus (keine Cloud, keine KI-Dienste).
 * Erkennt Deutsch (inkl. Schweizer Formulierungen), Englisch, Französisch und Italienisch.
 *
 * Es wird nichts interpretiert oder diagnostiziert: Der Text wird nur in die Felder des
 * Tagebuchs übertragen, damit man weniger tippen muss. Alles bleibt vor dem Speichern änderbar.
 */
object SpeechParser {

    data class Result(
        val symptoms: List<SymptomEntry> = emptyList(),
        val headache: Headache? = null,
        val triggers: List<String> = emptyList(),
        val wellbeing: Int = 0,
        val fatigue: Int = 0,
        val sleepHours: Float = 0f,
        val relapse: Boolean = false,
    ) {
        val isEmpty get() = symptoms.isEmpty() && headache == null && triggers.isEmpty() &&
            wellbeing == 0 && fatigue == 0 && sleepHours == 0f && !relapse
    }

    private val SYMPTOMS: Map<String, List<String>> = linkedMapOf(
        "fatigue" to listOf("müde", "müdigkeit", "erschöpf", "fatigue", "schlapp", "kraftlos", "energielos", "keine energie",
            "tired", "exhaust", "worn out", "no energy", "fatigué", "épuis", "stanc", "spossat", "esaust"),
        "tingling" to listOf("kribbel", "ameisenlaufen", "prickel", "tingl", "pins and needles", "fourmill", "picote", "formicol"),
        "numbness" to listOf("taub", "gefühllos", "pelzig", "numb", "engourd", "insensib", "intorpid", "insensibil"),
        "arm_pain" to listOf("armschmerz", "armweh", "schulterschmerz", "handschmerz", "arm pain", "douleur au bras", "mal au bras", "dolore al braccio"),
        "leg_pain" to listOf("beinschmerz", "beinweh", "knieschmerz", "wadenschmerz", "fussschmerz", "fußschmerz", "leg pain", "mal à la jambe", "mal aux jambes", "douleur à la jambe", "dolore alla gamba", "male alla gamba"),
        "back_pain" to listOf("rückenschmerz", "rückenweh", "kreuzschmerz", "back pain", "backache", "mal au dos", "mal de dos", "mal di schiena", "dolore alla schiena"),
        "nerve_pain" to listOf("nervenschmerz", "brennen", "brennend", "nerve pain", "burning", "douleur neuro", "brûlure", "dolore neuro", "bruciore"),
        "pain" to listOf("schmerz", "weh tut", "tut weh", "tat weh", "hat weh getan", "weh getan", "pain", "hurt", "ache", "douleur", "mal au", "mal aux", "dolore", "fa male"),
        "lhermitte" to listOf("lhermitte", "stromschlag", "elektrisch", "electric shock", "décharge électrique", "scossa"),
        "heat" to listOf("hitzeempfindlich", "uhthoff", "heat sensitiv", "sensible à la chaleur", "sensibile al caldo"),
        "weakness" to listOf("schwäche", "schwach", "kraftlosigkeit", "weak", "faibless", "faible", "debolezz", "debole"),
        "spasticity" to listOf("spastik", "spastisch", "steif", "verkrampf", "krampf", "spastic", "stiff", "cramp", "spasm", "raide", "crampe", "rigid", "spasm", "crampo"),
        "balance" to listOf("gleichgewicht", "wackelig", "unsicher auf", "balance", "unsteady", "équilibre", "equilibrio"),
        "gait" to listOf("gehen fällt", "gehschwierig", "laufen fällt", "gangbild", "hinken", "walking", "limp", "marche", "boit", "camminare", "zoppic"),
        "tremor" to listOf("zittern", "zitter", "tremor", "shaking", "tremblement", "trembl", "tremore", "trema"),
        "dizziness" to listOf("schwindel", "schwindlig", "dizzy", "dizziness", "vertigo", "vertige", "étourdi", "vertigin", "capogir"),
        "speech" to listOf("sprechen fällt", "sprachstörung", "lallen", "verwaschen", "speech", "slurr", "parole", "élocution", "parlare", "linguaggio"),
        "swallowing" to listOf("schluck", "swallow", "avaler", "déglut", "deglut", "ingoiare"),
        "blurred" to listOf("verschwommen", "unscharf", "sehstörung", "schlecht sehen", "sehnerv", "blurr", "blurry", "flou", "vue trouble", "offuscat", "sfocat"),
        "double" to listOf("doppelbild", "doppelt sehen", "double vision", "seeing double", "vision double", "diplopi", "vista doppia"),
        "eye_pain" to listOf("augenschmerz", "auge tut weh", "eye pain", "douleur à l'œil", "douleur oculaire", "dolore all'occhio", "dolore oculare"),
        "migraine" to listOf("migräne", "migraine", "emicrania"),
        "headache" to listOf("kopfschmerz", "kopfweh", "chopfweh", "schädel brummt", "brummschädel", "schädelweh", "headache", "head hurts", "mal de tête", "mal à la tête", "céphal", "mal di testa"),
        "nausea" to listOf("übel", "übelkeit", "erbrech", "nausea", "nauseous", "sick to my stomach", "vomit", "nausée", "vomi", "vomit"),
        "light" to listOf("lichtempfindlich", "licht stört", "blendet", "light sensitiv", "sensitive to light", "photophob", "sensible à la lumière", "fotofob", "sensibile alla luce"),
        "concentration" to listOf("konzentration", "unkonzentriert", "nebel im kopf", "brain fog", "concentrat", "focus", "brouillard", "concentrazione", "nebbia"),
        "memory" to listOf("vergesslich", "gedächtnis", "vergesse", "memory", "forgetful", "mémoire", "oubli", "memoria", "dimentic"),
        "mood" to listOf("traurig", "niedergeschlagen", "deprimiert", "gedrückt", "feel down", "feeling down", "sad", "depress", "low mood", "triste", "déprim", "abbattut", "giù"),
        "anxiety" to listOf("angst", "ängstlich", "unruhig", "nervös", "anxious", "anxiety", "worried", "anxi", "angoiss", "ansia", "ansios"),
        "sleep" to listOf("schlecht geschlafen", "nicht geschlafen", "kaum geschlafen", "schlafstörung", "wach gelegen", "insomnia", "couldn't sleep", "slept badly", "poorly slept", "mal dormi", "insomni", "dormito male"),
        "bladder" to listOf("blase", "harndrang", "wasserlassen", "inkontinenz", "pinkeln", "bladder", "urin", "vessie", "vescica"),
        "bowel" to listOf("darm", "verstopf", "durchfall", "bowel", "constipat", "diarrh", "intestin", "stitic"),
        "sexual" to listOf("sexuell", "libido", "sexual", "sexuel", "sessual"),
        "presyncope" to listOf("schwarz vor augen", "schwarz vor den augen", "schwarz vor dem auge", "fast ohnmächtig", "beinahe ohnmächtig",
            "fast umgekippt", "beinahe umgekippt", "präsynkope", "sterne gesehen", "kreislauf", "nearly fainted", "almost fainted", "almost passed out",
            "lightheaded", "light-headed", "went black", "presyncope", "presque évanoui", "voile noir", "failli m'évanouir", "tête qui tourne",
            "quasi svenuto", "quasi svenuta", "vista nera", "stavo per svenire"),
        "syncope" to listOf("ohnmacht", "ohnmächtig", "umgekippt", "zusammengeklappt", "zusammengebrochen", "bewusstlos", "bewusstsein verloren",
            "kollabiert", "synkope", "fainted", "passed out", "lost consciousness", "unconscious", "syncope", "évanoui", "perdu connaissance",
            "svenut", "perso i sensi", "perso conoscenza", "sincope"),
        "absence" to listOf("absence", "absenz", "kurz weg", "war weg", "weggetreten", "ins leere gestarrt", "ins leere geschaut", "blackout",
            "black out", "filmriss", "kurz abwesend", "abwesend gewesen", "moment vergessen", "kurz nicht da", "nicht mehr gewusst", "zoned out",
            "blanked out", "staring spell", "absent", "trou noir", "absente", "assenza", "vuoto di memoria"),
        "seizure" to listOf("epilep", "anfall gehabt", "krampfanfall", "epi-anfall", "epi anfall", "grand mal", "krampfte am ganzen", "gekrampft",
            "seizure", "convulsion", "crise d'épilepsie", "crise épilept", "convuls", "crisi epilett", "attacco epilett"),
    )

    /** Umgangssprachliche Formulierungen, die sich nicht als einzelnes Wort fassen lassen. */
    private val PATTERNS: Map<String, List<Regex>> = mapOf(
        "headache" to listOf(
            Regex("\\b(kopf|schädel|chopf|grind)\\b.{0,40}\\b(weh|schmerz|schmerzt|schmerzte|brummt|brummte|dröhnt|dröhnte|hämmert|pocht|platzt)"),
            Regex("\\b(weh|schmerz\\w*)\\b.{0,25}\\b(am|im) (kopf|schädel)"),
            Regex("\\bmy head\\b.{0,30}\\b(hurt|ache|pound|throb|kill)"),
            Regex("\\bmal (à la|a la) tête|\\bla tête.{0,20}\\b(fait mal|me fait|tape)"),
            Regex("\\b(la )?testa.{0,25}\\b(fa male|faceva male|scoppia|duole)"),
        ),
        // "Mein Bein tut weh", "Schmerzen im linken Arm", "my leg hurts" …
        "arm_pain" to listOf(
            Regex("\\b(arm|arme|armen|hand|hände|händen|schulter|schultern|ellbogen)\\b.{0,30}\\b(weh|schmerz\\w*|tut|tat)"),
            Regex("\\b(weh|schmerz\\w*)\\b.{0,25}\\b(arm|armen|hand|händen|schulter)\\b"),
            Regex("\\b(arm|arms|hand|hands|shoulder)\\b.{0,20}\\b(hurt|ache|pain)"),
            Regex("\\bmal (au|aux) (bras|main|mains|épaule)|\\b(braccio|braccia|mano|spalla).{0,20}\\b(fa male|fanno male|dolore)"),
        ),
        "leg_pain" to listOf(
            Regex("\\b(bein|beine|beinen|knie|fuss|fuß|füsse|füße|wade|waden|oberschenkel|hüfte)\\b.{0,30}\\b(weh|schmerz\\w*|tut|tat)"),
            Regex("\\b(weh|schmerz\\w*)\\b.{0,25}\\b(bein|beinen|knie|fuss|fuß|wade|waden|oberschenkel|hüfte)\\b"),
            Regex("\\b(leg|legs|knee|knees|foot|feet|hip)\\b.{0,20}\\b(hurt|ache|pain)"),
            Regex("\\bmal (à la|a la|aux) (jambe|jambes|genou|pied|pieds)|\\b(gamba|gambe|ginocchio|piede|piedi).{0,20}\\b(fa male|fanno male|dolore)"),
        ),
        "back_pain" to listOf(
            Regex("\\b(rücken|kreuz|nacken)\\b.{0,30}\\b(weh|schmerz\\w*|tut|tat)"),
            Regex("\\bmy back\\b.{0,20}\\b(hurt|ache|kill)|\\bschiena.{0,20}\\b(fa male|dolore)"),
        ),
        "seizure" to listOf(Regex("\\b(epileptisch\\w*|epi)\\b.{0,15}\\banfall|\\banfall\\b.{0,20}\\b(gehabt|bekommen|zuckungen|gekrampft)")),
    )

    private val TRIGGERS: Map<String, List<String>> = linkedMapOf(
        "heat" to listOf("hitze", "heiss", "heiß", "sauna", "warm gebadet", "heat", "hot day", "hot shower", "chaleur", "canicule", "caldo", "afa"),
        "stress" to listOf("stress", "gestresst", "hektik", "druck bei der arbeit", "stressed", "stressé", "stressat"),
        "little_sleep" to listOf("wenig geschlafen", "zu wenig schlaf", "kaum geschlafen", "schlecht geschlafen", "little sleep", "not enough sleep", "slept badly", "peu dormi", "mal dormi", "dormito poco", "dormito male"),
        "infection" to listOf("erkält", "infekt", "grippe", "fieber", "husten", "cold", "flu", "infection", "fever", "rhume", "fièvre", "infezione", "raffreddore", "febbre", "influenza"),
        "exertion" to listOf("anstreng", "sport", "training", "gewandert", "exercise", "workout", "exertion", "effort physique", "sforzo", "allenamento"),
        "weather" to listOf("wetter", "föhn", "gewitter", "luftdruck", "weather", "storm", "météo", "orage", "tempo", "temporale"),
        "screen" to listOf("bildschirm", "computer", "handy", "screen", "écran", "schermo"),
        "meal" to listOf("nichts gegessen", "nicht gegessen", "mahlzeit ausgelassen", "skipped a meal", "skipped meal", "didn't eat", "pas mangé", "sauté un repas", "non ho mangiato", "saltato il pasto"),
        "alcohol" to listOf("alkohol", "wein ", "weisswein", "rotwein", "bier ", "alcohol", "wine", "beer", "alcool", "vin ", "vino", "birra"),
        "cycle" to listOf("periode", "menstruation", "meine tage", "regelblutung", "period", "menstrua", "règles", "ciclo", "mestru"),
        "noise" to listOf("lärm", "laut", "noise", "loud", "bruit", "rumore"),
        "medication" to listOf("nebenwirkung", "vom medikament", "von den medikamenten", "wegen der tablette", "neues medikament",
            "side effect", "from the medication", "effet secondaire", "effets secondaires", "effetto collaterale", "effetti collaterali"),
        "dehydration" to listOf("zu wenig getrunken", "wenig getrunken", "durst", "dehydrat", "didn't drink", "thirsty", "pas assez bu", "poco bevuto", "disidrat"),
    )

    private val STRONG = listOf("sehr", "extrem", "stark", "heftig", "massiv", "unerträglich", "schlimm", "brutal", "mega",
        "very", "severe", "strong", "extreme", "terrible", "awful", "bad", "really", "unbearable",
        "très", "fort", "forte", "intense", "horrible", "terrible", "molto", "grave", "fortissim", "tremend")
    private val MILD = listOf("leicht", "etwas", "bisschen", "bitzeli", "wenig", "kaum", "minimal", "mild", "slight", "a bit", "a little", "little",
        "léger", "légère", "un peu", "peu", "lieve", "leggero", "leggera", "un po")
    private val NEGATION = listOf("kein", "keine", "keinen", "nicht", "ohne", "no ", "not ", "without", "never", "pas de", "pas d'", "sans", "aucun",
        "nessun", "senza", "non ")
    private val LEFT = listOf("links", "linke", "linken", "left", "gauche", "sinistr")
    private val RIGHT = listOf("rechts", "rechte", "rechten", "right", "droit", "destr")
    private val BOTH = listOf("beid", "both", "deux côtés", "des deux", "entramb", "tutti e due")

    private val RELAPSE = listOf("schub", "relapse", "flare", "poussée", "ricaduta", "recidiva")
    private val AURA = listOf("aura", "flimmer", "zickzack", "blitze", "zigzag", "flashing", "scintill", "zig-zag")
    private val SOUND = listOf("geräuschempfindlich", "lärmempfindlich", "sound sensitiv", "sensitive to sound", "phonophob", "sensible au bruit", "fonofob", "sensibile ai rumori")
    private val ACUTE_MEDS = listOf("ibuprofen", "ibuprofène", "paracetamol", "paracétamol", "dafalgan", "panadol", "aspirin", "aspirine", "naproxen",
        "novalgin", "metamizol", "minalgin", "irfen", "algifor", "voltaren", "diclofenac", "triptan", "sumatriptan", "rizatriptan", "zolmitriptan",
        "eletriptan", "naratriptan", "almotriptan", "frovatriptan", "maxalt", "relpax", "imigran", "zomig", "toradol", "mefenacid", "ponstan", "tachipirina", "moment", "brufen")

    private val NUMBER_WORDS = mapOf(
        "null" to 0, "eins" to 1, "ein" to 1, "eine" to 1, "zwei" to 2, "zwo" to 2, "drei" to 3, "vier" to 4, "fünf" to 5, "sechs" to 6, "sieben" to 7, "acht" to 8, "neun" to 9, "zehn" to 10,
        "zero" to 0, "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5, "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10,
        "zéro" to 0, "un" to 1, "une" to 1, "deux" to 2, "trois" to 3, "quatre" to 4, "cinq" to 5, "sept" to 7, "huit" to 8, "neuf" to 9, "dix" to 10,
        "uno" to 1, "due" to 2, "tre" to 3, "quattro" to 4, "cinque" to 5, "sei" to 6, "sette" to 7, "otto" to 8, "nove" to 9, "dieci" to 10,
    )

    private val HOURS = "(stunden|stunde|std|h|hours|hour|hrs|heures|heure|ore|ora)"
    private val SLEEP_WORDS = listOf("geschlafen", "schlaf", "slept", "sleep", "dormi", "sommeil", "dormito", "sonno")

    fun parse(raw: String): Result {
        val text = " " + normalizeNumbers(raw.lowercase()) + " "
        val clauses = text.split(Regex("[.;!?\\n]|,| und | aber | and | but | et | mais | e | ma ")).map { " $it " }

        val found = linkedMapOf<String, SymptomEntry>()
        for (clause in clauses) {
            for ((key, stems) in SYMPTOMS) {
                val idx = stems.firstNotNullOfOrNull { s -> clause.indexOf(s).takeIf { it >= 0 } }
                    ?: PATTERNS[key]?.firstNotNullOfOrNull { it.find(clause)?.range?.first }
                    ?: continue
                if (isNegated(clause, idx)) continue
                if (key == "syncope" && SYMPTOMS.getValue("presyncope").any { clause.contains(it) }) continue
                if (key == "presyncope" && clause.contains("kreislauf") && !Regex("kreislauf\\w*\\s*(probleme|zusammen|schwach|weg|kollaps)").containsMatchIn(clause)) continue
                if (key == "headache" || key == "migraine") found.remove("pain")
                if (key == "pain" && listOf("headache", "migraine", "nerve_pain", "eye_pain", "arm_pain", "leg_pain", "back_pain").any { found.containsKey(it) }) continue
                if (key == "pain" && SYMPTOMS.getValue("headache").any { clause.contains(it) }) continue
                val intensity = intensityOf(clause)
                val side = sideOf(clause)
                val existing = found[key]
                if (existing == null || intensity > existing.intensity) found[key] = SymptomEntry(key, intensity, side)
            }
        }

        // Kopfschmerz / Migräne
        fun isHead(c: String) = (SYMPTOMS.getValue("headache") + SYMPTOMS.getValue("migraine")).any { c.contains(it) } ||
            PATTERNS.getValue("headache").any { it.containsMatchIn(c) }
        val headIdx = clauses.indices.filter { isHead(clauses[it]) }
        val headClauses = headIdx.map { clauses[it] }
        val headache = if (found.containsKey("headache") || found.containsKey("migraine")) {
            val hc = headClauses.joinToString(" ")
            // Skala auch im nächsten Satzteil suchen: "Kopf tat extrem weh, sicher 10 von 10"
            val following = headIdx.flatMap { i -> listOfNotNull(clauses.getOrNull(i + 1), clauses.getOrNull(i + 2)) }.filter { mentionedSymptoms(it).isEmpty() }
            val pain = scaleOf(hc) ?: following.firstNotNullOfOrNull { scaleOf(it) }
                ?: when { UNBEARABLE.any { hc.contains(it) } -> 10; intensityOf(hc) == 3 -> 8; intensityOf(hc) == 1 -> 3; else -> 5 }
            val loc = when {
                BOTH.any { hc.contains(it) } -> "both"
                LEFT.any { hc.contains(it) } -> "left"
                RIGHT.any { hc.contains(it) } -> "right"
                listOf("stirn", "forehead", "front", "fronte").any { hc.contains(it) } -> "forehead"
                listOf("nacken", "genick", "neck", "nuque", "collo").any { hc.contains(it) } -> "neck"
                else -> ""
            }
            Headache(
                pain = pain.coerceIn(0, 10),
                location = loc,
                aura = AURA.any { text.contains(it) } && !negatedAnywhere(text, AURA),
                nausea = found.containsKey("nausea"),
                lightSensitive = found.containsKey("light"),
                soundSensitive = SOUND.any { text.contains(it) } || (found.containsKey("headache") && listOf("lärm stört", "noise bothers", "le bruit").any { text.contains(it) }),
                durationHours = durationOf(text) ?: 0f,
                acuteMed = ACUTE_MEDS.firstOrNull { text.contains(it) }?.replaceFirstChar { it.uppercase() } ?: "",
            )
        } else null

        // Schmerzskala auf die Symptome übertragen ("Kribbeln 7 von 10")
        clauses.forEachIndexed { i, c ->
            val sc = scaleOf(c) ?: return@forEachIndexed
            val here = mentionedSymptoms(c).ifEmpty { if (i > 0) mentionedSymptoms(clauses[i - 1]) else emptySet() }
            found.values.filter { it.key in here }.forEach { s ->
                found[s.key] = s.copy(intensity = when { sc >= 7 -> 3; sc >= 4 -> 2; else -> 1 })
            }
        }

        val triggers = TRIGGERS.filter { (_, stems) ->
            stems.any { s -> val i = text.indexOf(s); i >= 0 && !isNegated(text, i) }
        }.keys.toList()

        val sleepHours = sleepOf(clauses)
        val fatigue = found["fatigue"]?.let { 2 + it.intensity } ?: 0
        val wellbeing = wellbeingOf(clauses)
        val relapse = RELAPSE.any { s -> val i = text.indexOf(s); i >= 0 && !isNegated(text, i) }

        return Result(
            symptoms = found.values.toList(),
            headache = headache,
            triggers = triggers,
            wellbeing = wellbeing,
            fatigue = fatigue,
            sleepHours = sleepHours,
            relapse = relapse,
        )
    }

    private val UNBEARABLE = listOf("unerträglich", "nicht auszuhalten", "kaum auszuhalten", "schlimmste", "unbearable", "worst", "insupportable", "insopportabile")

    private fun mentionedSymptoms(c: String): Set<String> =
        SYMPTOMS.filter { (k, stems) -> stems.any { c.contains(it) } || PATTERNS[k]?.any { it.containsMatchIn(c) } == true }.keys

    private fun normalizeNumbers(t: String): String =
        t.split(Regex("(?<=\\s)|(?=\\s)")).joinToString("") { w -> NUMBER_WORDS[w]?.toString() ?: w }
            .replace("halbe stunde", "0.5 stunden").replace("half an hour", "0.5 hours")

    private fun isNegated(clause: String, idx: Int): Boolean {
        val window = clause.substring(maxOf(0, idx - 22), idx)
        return NEGATION.any { window.contains(it) }
    }

    private fun negatedAnywhere(text: String, stems: List<String>) =
        stems.any { s -> val i = text.indexOf(s); i >= 0 && isNegated(text, i) }

    private fun intensityOf(clause: String): Int = when {
        STRONG.any { Regex("\\b${Regex.escape(it)}").containsMatchIn(clause) } -> 3
        MILD.any { Regex("\\b${Regex.escape(it)}").containsMatchIn(clause) } -> 1
        else -> 2
    }

    private fun sideOf(clause: String): Side = when {
        BOTH.any { clause.contains(it) } -> Side.BOTH
        LEFT.any { clause.contains(it) } && RIGHT.any { clause.contains(it) } -> Side.BOTH
        LEFT.any { clause.contains(it) } -> Side.LEFT
        RIGHT.any { clause.contains(it) } -> Side.RIGHT
        else -> Side.NONE
    }

    /** "7 von 10", "7/10", "7 out of 10", "7 sur 10", "7 su 10", "stärke 7" */
    fun scaleOf(clause: String): Int? {
        Regex("(\\d{1,2})\\s*(von|/|out of|of|sur|su)\\s*10").find(clause)?.let { return it.groupValues[1].toInt().coerceIn(0, 10) }
        Regex("(stärke|level|niveau|livello|intensität|intensity|intensité|intensità)\\s*(\\d{1,2})").find(clause)?.let { return it.groupValues[2].toInt().coerceIn(0, 10) }
        return null
    }

    private fun durationOf(text: String): Float? {
        Regex("(seit|since|for|depuis|pendant|da|per)\\s*(\\d+(?:[.,]\\d+)?)\\s*$HOURS\\b").find(text)?.let {
            return it.groupValues[2].replace(',', '.').toFloatOrNull()
        }
        Regex("(\\d+(?:[.,]\\d+)?)\\s*$HOURS\\s*(lang|long|durant|di fila)").find(text)?.let {
            return it.groupValues[1].replace(',', '.').toFloatOrNull()
        }
        return null
    }

    private fun sleepOf(clauses: List<String>): Float {
        for (c in clauses) {
            if (SLEEP_WORDS.none { c.contains(it) }) continue
            Regex("(\\d+(?:[.,]\\d+)?)\\s*$HOURS\\b").find(c)?.let { m ->
                val v = m.groupValues[1].replace(',', '.').toFloatOrNull()
                if (v != null && v in 0f..16f) return v
            }
        }
        return 0f
    }

    private fun wellbeingOf(clauses: List<String>): Int {
        // Eindeutige Redewendungen: zählen auch ohne "mir geht es …"
        val phrases = listOf(
            3 to listOf("geht so", "es geht so", "so lala", "so la la", "es hat schlimmere tage", "es gab schon schlimmere tage", "hatte schon schlimmere tage",
                "schon schlimmer gehabt", "war schon schlimmer", "schlimmere tage gehabt", "gibt schlimmere tage", "durchzogen", "mittelmässig", "mittelmäßig",
                "nicht so schlecht", "nicht schlecht", "could be worse", "had worse days", "had worse", "so-so", "so so", "comme ci comme ça", "pas terrible",
                "così così", "potrebbe andare peggio", "ho avuto giorni peggiori", "j'ai connu pire"),
            1 to listOf("sehr schlecht", "furchtbar", "miserabel", "katastrophal", "beschissen", "scheisse", "scheiße", "zum vergessen", "horrortag",
                "schrecklich", "schlimmster tag", "terrible", "awful", "horrible", "very bad", "worst day", "très mal", "malissimo", "terribile", "molto male", "orribile"),
            2 to listOf("nicht so gut", "nicht gut", "nicht so toll", "eher schlecht", "ziemlich schlecht", "schlechter tag", "mieser tag", "schwieriger tag",
                "harter tag", "not great", "not good", "bad day", "rough day", "hard day", "pas bien", "mauvaise journée", "non bene", "brutta giornata", "giornata difficile"),
            5 to listOf("sehr gut", "super", "prima", "ausgezeichnet", "mega gut", "richtig gut", "bestens", "wunderbar", "great", "excellent", "very good",
                "fantastic", "très bien", "génial", "benissimo", "ottimo", "molto bene"),
            4 to listOf("ziemlich gut", "recht gut", "eigentlich gut", "guter tag", "gut gegangen", "geht gut", "geht mir gut", "geht es gut", "pretty good",
                "good day", "doing well", "feel good", "feeling good", "bonne journée", "ça va bien", "va bene", "sto bene", "bella giornata"),
        )
        val single = listOf(
            2 to listOf("schlecht", "mies", "bad", "poor", "mal", "male"),
            3 to listOf("mittel", "okay", "ok", "es geht", "alright", "fine", "ça va", "insomma"),
            4 to listOf("gut", "good", "well", "bien", "bene"),
        )
        val feelWords = listOf("geht", "fühl", "befind", "tag", "zwäg", "feel", "day", "doing", "sens", "journée", "va ", "sento", "giornata", "sto ", "war ")
        fun has(c: String, w: String) = Regex("(^|\\s)${Regex.escape(w)}(\\s|$)").containsMatchIn(c)
        for (c in clauses) {
            if (SLEEP_WORDS.any { c.contains(it) }) continue
            for ((score, words) in phrases) {
                // "super müde" ist kein guter Tag: positive Wörter nur ohne Symptom im selben Satzteil
                if (score >= 4 && mentionedSymptoms(c).isNotEmpty()) continue
                if (words.any { has(c, it) }) return score
            }
        }
        for (c in clauses) {
            if (SLEEP_WORDS.any { c.contains(it) }) continue
            if (feelWords.none { c.contains(it) }) continue
            if (mentionedSymptoms(c).isNotEmpty()) continue
            for ((score, words) in single) if (words.any { has(c, it) }) return score
        }
        return 0
    }
}
