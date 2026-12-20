# Ruhepol – MS- und Migräne-Tagebuch für Android

> **© 2026 Momik · Alle Rechte vorbehalten · Proprietäre Lizenz, siehe [LICENSE](LICENSE).**
> Weitergabe, Veröffentlichung veränderter Fassungen und jede kommerzielle Nutzung sind verboten.
> Teilen nur über den offiziellen Link: **https://github.com/Momik-jpg/ms-tagebuch**

Ein ruhiges, sehr einfach bedienbares Symptomtagebuch für Menschen mit Multipler Sklerose
und/oder Migräne. Alle Daten bleiben **verschlüsselt auf dem Handy**. Die App hat keine
Internet-Berechtigung.

## Funktionen

| Bereich | Was die App kann |
|---|---|
| Erfassen | Befinden (5 Gesichter), 30 MS-typische Symptome in 6 Gruppen, Stärke leicht/mittel/stark, Körperseite, Schub-Markierung, Notiz |
| Migräne/Kopfschmerz | Schmerz 0–10, Ort, Aura, Übelkeit, Licht-/Lärmempfindlichkeit, Dauer, Akutmedikament und Wirkung; Schnellknopf "Attacke erfassen" |
| Spracheingabe | Einfach erzählen. Der Text wird **auf dem Gerät** ausgewertet und füllt Symptome, Stärke, Seite, Schlaf, Auslöser, Schmerzskala ("7 von 10") automatisch aus. Deutsch (inkl. Schweizer Wendungen), Englisch, Französisch, Italienisch. Verneinungen ("kein Schwindel") werden erkannt. |
| Weitere Angaben | Müdigkeit 1–5, Schlafdauer und -qualität, 12 mögliche Auslöser, eigene Medikamentenliste zum Abhaken |
| Ansichten | Heute (mit 7-Tage-Streifen), Monatskalender, **Jahresansicht** (365 Kästchen), Übersicht mit Befindenskurve, häufigsten Symptomen und Auslösern |
| Export | **PDF** (Arztbericht mit Jahresstreifen), **Excel** (.xlsx mit Filter + eigenem Symptom-Blatt), **Word** (.docx), **CSV** |
| Erinnerungen | Tägliches Pop-up (nur wenn noch kein Eintrag), "in 1 Stunde"-Knopf, Medikamenten-Erinnerung, übersteht Neustart |
| Darstellung | Hell (warmes Papierweiss), Dunkel, **Ruhemodus** für Migränetage (sehr gedämpft, keine Animationen), grössere Schrift |
| Sprache | Folgt automatisch der Handysprache (DE/EN/FR/IT), eigene App-Sprache wählbar (Android 13+) |
| Sicherheit | AES-256-Datenbank, Schlüssel im Hardware-Keystore, App-Sperre (Fingerabdruck/Gesicht/PIN), Screenshot-Sperre, keine Cloud-Sicherung, verschlüsselte Sicherungsdatei mit Passwort, "Alle Daten löschen" |

## Technik

- Kotlin, Jetpack Compose, Material 3, minSdk 26 (Android 8), targetSdk 36 (Android 16, Pflicht für Google Play seit 31.08.2026)
- SQLCipher 4 (AES-256) für die Datenbank, Android Keystore (TEE/StrongBox) für den Schlüssel
- Keine Fremd-SDKs für Werbung, Analyse oder Absturzberichte
- Exporte ohne Zusatzbibliotheken (PdfDocument, OOXML direkt erzeugt)

Details: [docs/SICHERHEIT.md](docs/SICHERHEIT.md) · Veröffentlichung, Kosten und Dauer: [docs/VEROEFFENTLICHUNG.md](docs/VEROEFFENTLICHUNG.md)

## Bauen

```bash
./gradlew testDebugUnitTest assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Jeder Pull Request wird von GitHub Actions gebaut; die fertige APK liegt dann unter
"Actions → Lauf → Artifacts → ruhepol-debug-apk".

## Hinweis

Ruhepol ist ein persönliches Tagebuch und **kein Medizinprodukt**. Es stellt keine Diagnosen
und ersetzt keine ärztliche Beratung.
