package app.ruhepol.data

import androidx.annotation.StringRes
import app.ruhepol.R

/**
 * In der Schweiz verwendete Medikamente bei MS (und Migräne), zum schnellen Auswählen.
 * Quelle Verlaufstherapien: Schweizerische MS-Gesellschaft, „Verlaufstherapie“ (Stand Dez. 2026).
 * Dosierungen = übliche Erhaltungsdosis gemäss Fachinformation. Massgebend ist immer die ärztliche Verordnung;
 * alles bleibt nach dem Auswählen änderbar.
 */
enum class DrugForm(@StringRes val label: Int) {
    INJECTION_SC(R.string.form_injection_sc), INJECTION_IM(R.string.form_injection_im), INFUSION(R.string.form_infusion),
    TABLET(R.string.form_tablet), CAPSULE(R.string.form_capsule), SPRAY(R.string.form_spray), DROPS(R.string.form_drops),
    BUCCAL(R.string.form_buccal), RECTAL(R.string.form_rectal),
}

enum class DrugFreq(@StringRes val label: Int) {
    DAILY(R.string.freq_daily), TWICE_DAILY(R.string.freq_twice_daily), THREE_DAILY(R.string.freq_three_daily),
    EVERY_OTHER_DAY(R.string.freq_every_other_day), THREE_WEEKLY(R.string.freq_three_weekly), WEEKLY(R.string.freq_weekly),
    EVERY_2_WEEKS(R.string.freq_every_2_weeks), EVERY_4_WEEKS(R.string.freq_every_4_weeks), MONTHLY(R.string.freq_monthly),
    EVERY_6_MONTHS(R.string.freq_every_6_months), YEARLY_COURSE(R.string.freq_yearly_course), RELAPSE(R.string.freq_relapse),
    AS_NEEDED(R.string.freq_as_needed), AS_PRESCRIBED(R.string.freq_as_prescribed),
}

enum class DrugPurpose(@StringRes val label: Int) {
    COURSE(R.string.purpose_course), RELAPSE(R.string.purpose_relapse), SPASTICITY(R.string.purpose_spasticity),
    WALKING(R.string.purpose_walking), FATIGUE(R.string.purpose_fatigue), PAIN(R.string.purpose_pain),
    BLADDER(R.string.purpose_bladder), MIGRAINE_ACUTE(R.string.purpose_migraine_acute),
    MIGRAINE_PREVENT(R.string.purpose_migraine_prevent), SUPPLEMENT(R.string.purpose_supplement),
    EPILEPSY(R.string.purpose_epilepsy), SEIZURE_EMERGENCY(R.string.purpose_seizure_emergency),
}

data class MsDrug(
    val brand: String,
    val substance: String,
    val dose: String,
    val form: DrugForm,
    val freq: DrugFreq,
    val purpose: DrugPurpose,
    val offLabel: Boolean = false,
) {
    val name get() = if (brand == substance) brand else "$brand ($substance)"
}

object MsDrugs {
    val all: List<MsDrug> = listOf(
        // ---- Verlaufstherapien (Swissmedic-zugelassen) ----
        MsDrug("Aubagio", "Teriflunomid", "14 mg", DrugForm.TABLET, DrugFreq.DAILY, DrugPurpose.COURSE),
        MsDrug("Avonex", "Interferon beta-1a", "30 µg", DrugForm.INJECTION_IM, DrugFreq.WEEKLY, DrugPurpose.COURSE),
        MsDrug("Betaferon", "Interferon beta-1b", "250 µg", DrugForm.INJECTION_SC, DrugFreq.EVERY_OTHER_DAY, DrugPurpose.COURSE),
        MsDrug("Briumvi", "Ublituximab", "450 mg", DrugForm.INFUSION, DrugFreq.EVERY_6_MONTHS, DrugPurpose.COURSE),
        MsDrug("Copaxone 20 mg", "Glatirameracetat", "20 mg", DrugForm.INJECTION_SC, DrugFreq.DAILY, DrugPurpose.COURSE),
        MsDrug("Copaxone 40 mg", "Glatirameracetat", "40 mg", DrugForm.INJECTION_SC, DrugFreq.THREE_WEEKLY, DrugPurpose.COURSE),
        MsDrug("Dimethylfumarat Generikum", "Dimethylfumarat", "240 mg", DrugForm.CAPSULE, DrugFreq.TWICE_DAILY, DrugPurpose.COURSE),
        MsDrug("Fingolimod Generikum", "Fingolimod", "0,5 mg", DrugForm.CAPSULE, DrugFreq.DAILY, DrugPurpose.COURSE),
        MsDrug("Gilenya", "Fingolimod", "0,5 mg", DrugForm.CAPSULE, DrugFreq.DAILY, DrugPurpose.COURSE),
        MsDrug("Glatiramyl 20 mg", "Glatirameracetat", "20 mg", DrugForm.INJECTION_SC, DrugFreq.DAILY, DrugPurpose.COURSE),
        MsDrug("Glatiramyl 40 mg", "Glatirameracetat", "40 mg", DrugForm.INJECTION_SC, DrugFreq.THREE_WEEKLY, DrugPurpose.COURSE),
        MsDrug("Kesimpta", "Ofatumumab", "20 mg", DrugForm.INJECTION_SC, DrugFreq.MONTHLY, DrugPurpose.COURSE),
        MsDrug("Lemtrada", "Alemtuzumab", "12 mg/Tag", DrugForm.INFUSION, DrugFreq.YEARLY_COURSE, DrugPurpose.COURSE),
        MsDrug("Mavenclad", "Cladribin", "10 mg", DrugForm.TABLET, DrugFreq.YEARLY_COURSE, DrugPurpose.COURSE),
        MsDrug("Mayzent", "Siponimod", "2 mg", DrugForm.TABLET, DrugFreq.DAILY, DrugPurpose.COURSE),
        MsDrug("Natalizumab Biosimilar (Tyruko)", "Natalizumab", "300 mg", DrugForm.INFUSION, DrugFreq.EVERY_4_WEEKS, DrugPurpose.COURSE),
        MsDrug("Ocrevus", "Ocrelizumab", "600 mg", DrugForm.INFUSION, DrugFreq.EVERY_6_MONTHS, DrugPurpose.COURSE),
        MsDrug("Ocrevus subkutan", "Ocrelizumab", "920 mg", DrugForm.INJECTION_SC, DrugFreq.EVERY_6_MONTHS, DrugPurpose.COURSE),
        MsDrug("Plegridy", "Peginterferon beta-1a", "125 µg", DrugForm.INJECTION_SC, DrugFreq.EVERY_2_WEEKS, DrugPurpose.COURSE),
        MsDrug("Ponvory", "Ponesimod", "20 mg", DrugForm.TABLET, DrugFreq.DAILY, DrugPurpose.COURSE),
        MsDrug("Rebif 22", "Interferon beta-1a", "22 µg", DrugForm.INJECTION_SC, DrugFreq.THREE_WEEKLY, DrugPurpose.COURSE),
        MsDrug("Rebif 44", "Interferon beta-1a", "44 µg", DrugForm.INJECTION_SC, DrugFreq.THREE_WEEKLY, DrugPurpose.COURSE),
        MsDrug("Rituximab", "Rituximab", "500–1000 mg", DrugForm.INFUSION, DrugFreq.EVERY_6_MONTHS, DrugPurpose.COURSE, offLabel = true),
        MsDrug("Tecfidera", "Dimethylfumarat", "240 mg", DrugForm.CAPSULE, DrugFreq.TWICE_DAILY, DrugPurpose.COURSE),
        MsDrug("Teriflunomid Generikum", "Teriflunomid", "14 mg", DrugForm.TABLET, DrugFreq.DAILY, DrugPurpose.COURSE),
        MsDrug("Tysabri Infusion", "Natalizumab", "300 mg", DrugForm.INFUSION, DrugFreq.EVERY_4_WEEKS, DrugPurpose.COURSE),
        MsDrug("Tysabri subkutan", "Natalizumab", "300 mg", DrugForm.INJECTION_SC, DrugFreq.EVERY_4_WEEKS, DrugPurpose.COURSE),
        MsDrug("Vumerity", "Diroximelfumarat", "462 mg", DrugForm.CAPSULE, DrugFreq.TWICE_DAILY, DrugPurpose.COURSE),
        MsDrug("Zeposia", "Ozanimod", "0,92 mg", DrugForm.CAPSULE, DrugFreq.DAILY, DrugPurpose.COURSE),
        // ---- Schubtherapie ----
        MsDrug("Solu-Medrol", "Methylprednisolon", "500–1000 mg", DrugForm.INFUSION, DrugFreq.RELAPSE, DrugPurpose.RELAPSE),
        MsDrug("Medrol", "Methylprednisolon", "", DrugForm.TABLET, DrugFreq.RELAPSE, DrugPurpose.RELAPSE),
        // ---- Beschwerden ----
        MsDrug("Fampyra", "Fampridin", "10 mg", DrugForm.TABLET, DrugFreq.TWICE_DAILY, DrugPurpose.WALKING),
        MsDrug("Lioresal", "Baclofen", "5–25 mg", DrugForm.TABLET, DrugFreq.THREE_DAILY, DrugPurpose.SPASTICITY),
        MsDrug("Sirdalud", "Tizanidin", "2–4 mg", DrugForm.TABLET, DrugFreq.THREE_DAILY, DrugPurpose.SPASTICITY),
        MsDrug("Sativex", "Nabiximols", "", DrugForm.SPRAY, DrugFreq.AS_PRESCRIBED, DrugPurpose.SPASTICITY),
        MsDrug("Lyrica", "Pregabalin", "75–150 mg", DrugForm.CAPSULE, DrugFreq.TWICE_DAILY, DrugPurpose.PAIN),
        MsDrug("Neurontin", "Gabapentin", "300 mg", DrugForm.CAPSULE, DrugFreq.THREE_DAILY, DrugPurpose.PAIN),
        MsDrug("Cymbalta", "Duloxetin", "60 mg", DrugForm.CAPSULE, DrugFreq.DAILY, DrugPurpose.PAIN),
        MsDrug("Amantadin (Symmetrel)", "Amantadin", "100 mg", DrugForm.TABLET, DrugFreq.TWICE_DAILY, DrugPurpose.FATIGUE, offLabel = true),
        MsDrug("Modasomil", "Modafinil", "100–200 mg", DrugForm.TABLET, DrugFreq.DAILY, DrugPurpose.FATIGUE, offLabel = true),
        MsDrug("Ditropan", "Oxybutynin", "5 mg", DrugForm.TABLET, DrugFreq.TWICE_DAILY, DrugPurpose.BLADDER),
        MsDrug("Vesicare", "Solifenacin", "5 mg", DrugForm.TABLET, DrugFreq.DAILY, DrugPurpose.BLADDER),
        MsDrug("Betmiga", "Mirabegron", "50 mg", DrugForm.TABLET, DrugFreq.DAILY, DrugPurpose.BLADDER),
        MsDrug("Vitamin D3", "Cholecalciferol", "", DrugForm.DROPS, DrugFreq.AS_PRESCRIBED, DrugPurpose.SUPPLEMENT),
        // ---- Kopfschmerz / Migräne ----
        MsDrug("Algifor", "Ibuprofen", "400 mg", DrugForm.TABLET, DrugFreq.AS_NEEDED, DrugPurpose.MIGRAINE_ACUTE),
        MsDrug("Dafalgan", "Paracetamol", "500–1000 mg", DrugForm.TABLET, DrugFreq.AS_NEEDED, DrugPurpose.MIGRAINE_ACUTE),
        MsDrug("Imigran", "Sumatriptan", "50–100 mg", DrugForm.TABLET, DrugFreq.AS_NEEDED, DrugPurpose.MIGRAINE_ACUTE),
        MsDrug("Maxalt", "Rizatriptan", "10 mg", DrugForm.TABLET, DrugFreq.AS_NEEDED, DrugPurpose.MIGRAINE_ACUTE),
        MsDrug("Relpax", "Eletriptan", "40 mg", DrugForm.TABLET, DrugFreq.AS_NEEDED, DrugPurpose.MIGRAINE_ACUTE),
        MsDrug("Zomig", "Zolmitriptan", "2,5 mg", DrugForm.TABLET, DrugFreq.AS_NEEDED, DrugPurpose.MIGRAINE_ACUTE),
        MsDrug("Aimovig", "Erenumab", "70–140 mg", DrugForm.INJECTION_SC, DrugFreq.MONTHLY, DrugPurpose.MIGRAINE_PREVENT),
        MsDrug("Ajovy", "Fremanezumab", "225 mg", DrugForm.INJECTION_SC, DrugFreq.MONTHLY, DrugPurpose.MIGRAINE_PREVENT),
        MsDrug("Emgality", "Galcanezumab", "120 mg", DrugForm.INJECTION_SC, DrugFreq.MONTHLY, DrugPurpose.MIGRAINE_PREVENT),
        // ---- Epilepsie (Dauertherapie) und Notfall bei Anfall ----
        MsDrug("Briviact", "Brivaracetam", "50–100 mg", DrugForm.TABLET, DrugFreq.TWICE_DAILY, DrugPurpose.EPILEPSY),
        MsDrug("Depakine Chrono", "Valproat", "500 mg", DrugForm.TABLET, DrugFreq.TWICE_DAILY, DrugPurpose.EPILEPSY),
        MsDrug("Fycompa", "Perampanel", "4–8 mg", DrugForm.TABLET, DrugFreq.DAILY, DrugPurpose.EPILEPSY),
        MsDrug("Keppra", "Levetiracetam", "500–1500 mg", DrugForm.TABLET, DrugFreq.TWICE_DAILY, DrugPurpose.EPILEPSY),
        MsDrug("Lamictal", "Lamotrigin", "100–200 mg", DrugForm.TABLET, DrugFreq.TWICE_DAILY, DrugPurpose.EPILEPSY),
        MsDrug("Levetiracetam Generikum", "Levetiracetam", "500–1500 mg", DrugForm.TABLET, DrugFreq.TWICE_DAILY, DrugPurpose.EPILEPSY),
        MsDrug("Lamotrigin Generikum", "Lamotrigin", "100–200 mg", DrugForm.TABLET, DrugFreq.TWICE_DAILY, DrugPurpose.EPILEPSY),
        MsDrug("Ontozry", "Cenobamat", "100–200 mg", DrugForm.TABLET, DrugFreq.DAILY, DrugPurpose.EPILEPSY),
        MsDrug("Orfiril", "Valproat", "300–600 mg", DrugForm.TABLET, DrugFreq.TWICE_DAILY, DrugPurpose.EPILEPSY),
        MsDrug("Phenhydan", "Phenytoin", "100 mg", DrugForm.TABLET, DrugFreq.THREE_DAILY, DrugPurpose.EPILEPSY),
        MsDrug("Rivotril", "Clonazepam", "0,5–2 mg", DrugForm.TABLET, DrugFreq.TWICE_DAILY, DrugPurpose.EPILEPSY),
        MsDrug("Tegretol", "Carbamazepin", "200–400 mg", DrugForm.TABLET, DrugFreq.TWICE_DAILY, DrugPurpose.EPILEPSY),
        MsDrug("Topamax", "Topiramat", "50–100 mg", DrugForm.TABLET, DrugFreq.TWICE_DAILY, DrugPurpose.EPILEPSY),
        MsDrug("Trileptal", "Oxcarbazepin", "300–600 mg", DrugForm.TABLET, DrugFreq.TWICE_DAILY, DrugPurpose.EPILEPSY),
        MsDrug("Urbanyl", "Clobazam", "10 mg", DrugForm.TABLET, DrugFreq.TWICE_DAILY, DrugPurpose.EPILEPSY),
        MsDrug("Vimpat", "Lacosamid", "100–200 mg", DrugForm.TABLET, DrugFreq.TWICE_DAILY, DrugPurpose.EPILEPSY),
        MsDrug("Zonegran", "Zonisamid", "100–300 mg", DrugForm.CAPSULE, DrugFreq.DAILY, DrugPurpose.EPILEPSY),
        MsDrug("Buccolam", "Midazolam", "5–10 mg", DrugForm.BUCCAL, DrugFreq.AS_NEEDED, DrugPurpose.SEIZURE_EMERGENCY),
        MsDrug("Diazepam Rektaltube", "Diazepam", "5–10 mg", DrugForm.RECTAL, DrugFreq.AS_NEEDED, DrugPurpose.SEIZURE_EMERGENCY),
    ).sortedBy { it.brand.lowercase() }

    fun search(q: String): List<MsDrug> {
        val t = q.trim().lowercase()
        if (t.isEmpty()) return all
        return all.filter { it.brand.lowercase().contains(t) || it.substance.lowercase().contains(t) }
    }
}
