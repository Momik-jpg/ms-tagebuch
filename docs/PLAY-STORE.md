# Google Play: Texte und Antworten für die Play Console

## Store-Eintrag (Deutsch)

**App-Name (max. 30):** Ruhepol – Gesundheitstagebuch

**Kurzbeschreibung (max. 80):** Symptome, Kopfschmerzen und Medikamente ruhig festhalten. Offline & verschlüsselt.

**Beschreibung:**
Ruhepol ist ein ruhiges, einfaches persönliches Gesundheitstagebuch: Du hältst fest, wie es dir geht, und behältst den Überblick. Ruhepol bewertet nichts und gibt keine Empfehlungen.

• Antippen statt tippen: Befinden, Symptome, Stärke und Seite in Sekunden
• Kopfschmerz- und Migräne-Tagebuch mit Schmerzstärke, Dauer, Aura und Akutmedikament
• Regelmässige Medikamente zählen automatisch, nur Ausgelassenes antippen
• Eigene Medikamente mit Menge und Häufigkeit erfassen (mit Suchliste)
• Kalender, Jahresübersicht und Auswertung
• Export als PDF, Word, Excel und CSV für die Sprechstunde
• Erinnerungen um 7, 12 und 18 Uhr
• Hell, dunkel, hoher Kontrast, grosse Schrift
• Optionale Spracheingabe

Datenschutz: Keine Internet-Berechtigung, kein Konto, keine Werbung, kein Tracking. Alle Daten bleiben verschlüsselt (AES-256) auf deinem Handy.

Ruhepol ist kein Medizinprodukt und stellt keine Diagnosen, behandelt, heilt oder verhindert keine Krankheit. Besprich Beschwerden immer mit deiner Ärztin oder deinem Arzt.

## Store listing (English)

**Name:** Ruhepol – Health Diary
**Short:** Track symptoms, headaches and medication calmly. Offline & encrypted.
**Disclaimer (required):** Ruhepol is not a medical device and does not diagnose, treat, cure, or prevent any medical condition. Always consult a healthcare professional.

## Datensicherheit (Data safety)

- Erhebt die App Nutzerdaten? **Nein** (keine Daten verlassen das Gerät, keine INTERNET-Berechtigung).
- Werden Daten geteilt? **Nein**.
- Verschlüsselung bei der Übertragung: nicht zutreffend (keine Übertragung).
- Löschung: In der App unter Einstellungen → Daten → Alle Daten löschen.

## Gesundheits-Apps-Erklärung (Health apps declaration)

Weg (Stand 20.12.2026): **persönliches Konto**, keine Firma nötig.
- Kategorie im Store: **Gesundheit & Fitness** (nicht "Medizin").
- In der Erklärung nur **Gesundheit und Fitness** ankreuzen (persönliches Tracking), NICHT "Medizinisch" und NICHT "Medizinprodukt".
- Begründung nach Google (answer 13996367): Health-&-Fitness-Apps "let users track … information about their personal health". Medizinische Apps dagegen "enhance medical care, facilitate diagnosis and treatment" (z. B. Patientenportale, Telemedizin, Fernüberwachung, Symptom-Checker) und brauchen ein Organisationskonto (answer 13634885).
- Ruhepol passt zu Ersterem: nur Notizen fürs eigene Gerät, keine Auswertung mit Diagnose, keine Therapieempfehlung, keine Übermittlung an Ärzte.
- Texte darum ohne Krankheitsversprechen ("hilft bei MS", "Krankheitsmanagement" vermeiden). Hinweis "kein Medizinprodukt" bleibt.
- Restrisiko: Die Prüfung entscheidet Google. Lehnt Google ab, steht in der Ablehnung der Grund; dann Texte weiter anpassen oder Einspruch einlegen.

## Berechtigungen

- `RECORD_AUDIO`: nur für die optionale Spracheingabe; Hinweis-Dialog vor der Abfrage ist eingebaut.
- `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`: Erinnerungen.
- `USE_BIOMETRIC`: App-Sperre.

## Inhaltsbewertung (IARC)

Kategorie Gesundheit/Referenz, keine Gewalt, keine Nutzerinteraktion, kein Teilen des Standorts, keine Käufe → erwartet: ab 0 / PEGI 3.

## Build

`Ruhepol-play.aab` aus dem GitHub-Release *test-build* hochladen. Signiert mit dem Upload-Schlüssel (GitHub-Secret);
in der Play Console **Play App Signing** aktiviert lassen.
