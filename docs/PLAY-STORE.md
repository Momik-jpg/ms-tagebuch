# Google Play: Texte und Antworten für die Play Console

## Store-Eintrag (Deutsch)

**App-Name (max. 30):** Ruhepol – Gesundheitstagebuch

**Kurzbeschreibung (max. 80):** Symptome, Kopfschmerzen und Medikamente ruhig festhalten. Offline & verschlüsselt.

**Beschreibung:**
Ruhepol ist ein ruhiges, einfaches persönliches Gesundheitstagebuch: Du hältst fest, wie es dir geht, und behältst den Überblick. Ruhepol bewertet nichts und gibt keine Empfehlungen.

• Antippen statt tippen: Befinden, Symptome, Stärke und Seite in Sekunden
• Kopfschmerz- und Migräne-Tagebuch mit Schmerzstärke, Dauer, Aura und Akutmedikament
• Regelmässige Medikamente zählen automatisch nach Plan, nur Ausgelassenes antippen
• Spritzen-Symbol im Monatskalender für regelmässige Spritzen-Medikamente (z. B. 1× pro Monat)
• Eigene Medikamente mit Menge und Häufigkeit erfassen (mit Suchliste)
• Kalender mit Filter „Nur Kopfweh“, Jahresübersicht und Auswertung
• Export als PDF, Word, Excel und CSV für die Sprechstunde
• Optionaler Direkt-Abgleich zweier eigener Geräte per QR-Code, verschlüsselt im eigenen WLAN
• Erinnerungen um 7, 12 und 18 Uhr
• Hell, Dunkel, Ruhemodus, Katzen-Modus (hell/dunkel), hoher Kontrast, grosse Schrift
• Optionale Spracheingabe

Datenschutz: Kein Server, keine Cloud, kein Konto, keine Werbung, kein Tracking. Alle Daten bleiben verschlüsselt (AES-256) auf deinen Geräten (optionaler Direkt-Abgleich zweier eigener Geräte nur verschlüsselt im eigenen WLAN).

Ruhepol ist kein Medizinprodukt und stellt keine Diagnosen, behandelt, heilt oder verhindert keine Krankheit. Besprich Beschwerden immer mit deiner Ärztin oder deinem Arzt.

## Store listing (English)

**Name:** Ruhepol – Health Diary

**Short:** Track symptoms, headaches and medication calmly. Local & encrypted.

**Description:**
Ruhepol is a calm, simple personal health diary: record how you feel and keep an overview. Ruhepol does not evaluate anything and does not give recommendations.

• Tap instead of type: wellbeing, symptoms, intensity and side in seconds
• Headache and migraine diary with pain level, duration, aura and acute medication
• Regular medications are tracked automatically by schedule; only tap what you skipped
• Syringe icon in the monthly calendar for scheduled injection medications (e.g. once a month)
• Add your own medications with amount and schedule (with searchable list)
• Calendar with "Headache only" filter, year overview and insights
• Export as PDF, Word, Excel and CSV for appointments
• Optional encrypted sync between two of your own devices over your local Wi-Fi via QR code (no server, no cloud)
• Reminders at 7 am, 12 pm and 6 pm
• Light, dark, calm mode, cat themes (light/dark), high contrast, large text
• Optional voice input

Privacy: No server, no cloud, no account, no ads, no tracking. All data stays encrypted (AES-256) on your devices (optional direct sync between two of your own devices uses encrypted local Wi-Fi only).

Ruhepol is not a medical device and does not diagnose, treat, cure, or prevent any medical condition. Always consult a healthcare professional.

## Datensicherheit (Data safety)

- Erhebt die App Nutzerdaten? **Nein** (keine Übertragung an den Herausgeber, keinen Server oder Dritte; der optionale WLAN-Abgleich bleibt ausschliesslich lokal und AES-256-GCM-verschlüsselt zwischen den eigenen Geräten).
- Werden Daten geteilt? **Nein**.
- Verschlüsselung bei der Übertragung: nicht zutreffend (keine Übertragung an Server; der optionale lokale Direkt-Abgleich zwischen eigenen Geräten nutzt AES-256-GCM).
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
- `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`: lokale Erinnerungen.
- `USE_BIOMETRIC`: optionale App-Sperre.
- `CAMERA` (optionales Hardware-Feature, `required="false"`): nur zum Scannen des QR-Codes beim einmaligen Koppeln zweier eigener Geräte für den WLAN-Abgleich.
- `INTERNET`, `ACCESS_NETWORK_STATE`, `CHANGE_NETWORK_STATE`: ausschliesslich für den optionalen, AES-256-GCM-verschlüsselten Direkt-Abgleich gekoppelter Geräte im eigenen WLAN (kein Server, keine Cloud, kein Mobilfunk).
- `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CONNECTED_DEVICE`: hält den lokalen WLAN-Abgleich zweier gekoppelter Geräte aktiv, solange die Kopplung besteht. In der Play Console unter „App-Inhalte → Berechtigungen für Vordergrunddienste“ den Typ `connectedDevice` deklarieren und ein kurzes Nachweis-Video der QR-Kopplung hochladen.

## Inhaltsbewertung (IARC)

Kategorie Gesundheit/Referenz, keine Gewalt, keine Nutzerinteraktion, kein Teilen des Standorts, keine Käufe → erwartet: ab 0 / PEGI 3.

## Build

`Ruhepol-play.aab` aus dem GitHub-Release *test-build* hochladen. Signiert mit dem Upload-Schlüssel (GitHub-Secret);
in der Play Console **Play App Signing** aktiviert lassen.
