# Veröffentlichung im Google Play Store: Kosten, Dauer, Schritte

Stand der Recherche: 26. Dezember 2026. Vor dem Einreichen bitte in der Play Console nochmals prüfen,
Google ändert die Regeln regelmässig.

## Kosten

| Posten | Kosten | Bemerkung |
|---|---|---|
| Google Play Entwicklerkonto | **25 USD einmalig** (ca. 22 CHF) | Gilt lebenslang, für beliebig viele Apps |
| Android Developer Verification (neu seit 2026) | im Play-Konto enthalten | Identitätsprüfung mit amtlichem Ausweis; für Organisationen zusätzlich D-U-N-S-Nummer (gratis, bis 28 Tage Wartezeit) |
| Apple App Store (falls später iOS) | 99 USD pro Jahr | nur zur Info |
| Laufende Kosten der App | **0 CHF** | Kein Server, keine Cloud: die App speichert alles lokal |
| Optional: Datenschutz-Prüfung durch Juristin/Jurist | ca. 500–2 000 CHF | Empfohlen, weil du als Herausgeber für Gesundheitsdaten verantwortlich bist |
| Optional: eigene Webseite für die Datenschutzerklärung | 0–10 CHF/Monat | Play verlangt eine öffentlich erreichbare URL (z. B. GitHub Pages gratis) |

## Dauer (realistisch)

| Schritt | Dauer |
|---|---|
| Konto anlegen und Identität verifizieren | 1–3 Tage (Organisation mit D-U-N-S: bis 4 Wochen) |
| **Geschlossener Test: mindestens 12 Tester während 14 Tagen am Stück** (Pflicht für neue private Konten seit Nov. 2023) | **mind. 14 Tage** |
| Antrag auf Produktionszugang, Prüfung durch Google | meist ≤ 7 Tage |
| Prüfung der ersten Version (Gesundheits-App) | 1–7 Tage |
| **Total** | **ca. 3–5 Wochen** |

Tipp: Mit einem **Organisationskonto** (Firma/Verein mit D-U-N-S) entfällt der 12-Tester-Test.

## Was Google für diese App verlangt

1. **Target API 36** (Android 16): erfüllt.
2. **Datenschutzerklärung** als öffentliche URL und in der App: Text ist in der App in allen vier Sprachen
   (Einstellungen → Datenschutzerklärung) inklusive Herausgeber-Angaben (`Momik, Aarau, Schweiz – momik69420@gmail.com`)
   und Abschnitt zum optionalen WLAN-Abgleich bereits vollständig eingetragen. Für die Play Console muss derselbe Text
   nur noch zusätzlich unter einer öffentlichen URL (z. B. GitHub Pages) bereitgestellt werden.
3. **Formular "Datensicherheit" (Data safety)**: Antworten für Ruhepol:
   - Erhebt die App Nutzerdaten, die an den Herausgeber, Server oder Dritte gehen? **Nein** (der optionale Direkt-Abgleich bleibt ausschliesslich lokal und AES-256-GCM-verschlüsselt im eigenen WLAN zwischen den eigenen Geräten).
   - Werden Daten geteilt? **Nein.**
   - Verschlüsselung bei der Übertragung: entfällt (keine Server-Übertragung; lokaler WLAN-Abgleich ist AES-256-GCM-verschlüsselt).
   - Kann man die Löschung beantragen? Ja, direkt in der App ("Alle Daten löschen").
4. **Gesundheits-App-Erklärung (Health apps declaration)** unter "App-Inhalte": Kategorie
   "Gesundheit und Fitness / Krankheitsmanagement, persönliches Tagebuch". Keine Health-Connect-Nutzung. Details in `docs/PLAY-STORE.md`.
5. **Berechtigungen begründen**:
   - Mikrofon (`RECORD_AUDIO`): nur optionale Spracheingabe auf Knopfdruck (mit Vorab-Hinweis).
   - Benachrichtigungen (`POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`): lokale Erinnerungen.
   - Biometrie (`USE_BIOMETRIC`): optionale App-Sperre.
   - Kamera (`CAMERA`, optional): nur zum Scannen des QR-Codes beim einmaligen Koppeln zweier eigener Geräte.
   - Lokales Netzwerk (`INTERNET`, `ACCESS_NETWORK_STATE`, `CHANGE_NETWORK_STATE`) & Vordergrunddienst (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CONNECTED_DEVICE`): nur für den optionalen, verschlüsselten Direkt-Abgleich gekoppelter Geräte im eigenen WLAN. In der Play Console für `connectedDevice` ein kurzes Nachweis-Video der QR-Kopplung einreichen.
6. **Hinweis "Kein Medizinprodukt"**: in der Einführung und in der Datenschutzerklärung vorhanden.
7. **Signierschlüssel**: Upload-Key erstellen (`keytool`), sicher aufbewahren (Passwortmanager + Offline-Kopie),
   Play App Signing aktivieren. Der Build liest ihn aus Umgebungsvariablen (`RUHEPOL_KEYSTORE` usw.),
   er gehört nie ins Repo.
8. **Store-Eintrag**: Icon 512×512, Feature-Grafik 1024×500, mind. 2 Screenshots, Kurz- und Langbeschreibung (DE/EN/FR/IT).

## Rechtliches (Schweiz / EU), kurz

- **DSG (Schweiz)** und **DSGVO (EU)**: Gesundheitsdaten sind besonders schützenswert. Weil die Daten das Gerät
  nie verlassen und der Herausgeber keinen Zugriff hat, sind die Pflichten stark reduziert. Trotzdem nötig:
  transparente Datenschutzerklärung (vorhanden), ausdrückliche Einwilligung (beim ersten Start, vorhanden),
  Löschmöglichkeit (vorhanden), Datenschutz durch Technik (vorhanden).
- **Medizinprodukte (MepV / EU-MDR)**: Ein reines Tagebuch, das nur aufzeichnet und keine Diagnose oder
  Therapieempfehlung abgibt, gilt in der Regel nicht als Medizinprodukt. Die Sprachauswertung überträgt
  nur Gesagtes in Felder und interpretiert nichts. **Keine Funktionen hinzufügen, die Schübe "erkennen" oder
  Behandlungen empfehlen**, sonst kann die App zum Medizinprodukt werden (Swissmedic-Pflichten).
  Leitfaden: e-health-suisse.ch "Leitfaden für App-Entwickler".

## Quellen

- Google Play, Testanforderungen für neue Konten: https://support.google.com/googleplay/android-developer/answer/14151465
- Android Developer Verification: https://support.google.com/android-developer-console/answer/16561738
- Target-API-Anforderungen: https://developer.android.com/google/play/requirements/target-sdk
- Gesundheits-Apps auf Google Play: https://support.google.com/googleplay/android-developer/answer/13996367
- Swissmedic, Software als Medizinprodukt: https://www.swissmedic.ch
- eHealth Suisse, Leitfaden App-Entwickler: https://www.e-health-suisse.ch/upload/documents/Leitfaden_App_Entwickler.pdf
- OWASP Mobile Security: https://cheatsheetseries.owasp.org/cheatsheets/Mobile_Application_Security_Cheat_Sheet.html

## Testversion als Update

Die Testversion (`app.ruhepol.debug`) wird in GitHub Actions mit einem festen Testschlüssel signiert.
Er liegt nur als GitHub-Secret vor (`RUHEPOL_TEST_KEYSTORE_B64`, `RUHEPOL_TEST_KEYSTORE_PASSWORD`), nie im Repo.
Die Versionsnummer steigt mit jedem Build, darum installiert sich jede neue Testversion als Update.
Für den Play Store wird ein eigener, separater Schlüssel verwendet.
