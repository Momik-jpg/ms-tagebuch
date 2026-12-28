# Ruhepol – MS- und Migräne-Tagebuch für Android

> **© 2026 Momik · Alle Rechte vorbehalten · Proprietäre Lizenz, siehe [LICENSE](LICENSE).**
> Weitergabe, Veröffentlichung veränderter Fassungen und jede kommerzielle Nutzung sind verboten.
> Teilen nur über den offiziellen Link: **https://github.com/Momik-jpg/ms-tagebuch**

Ein ruhiges, sehr einfach bedienbares Symptomtagebuch für Menschen mit Multipler Sklerose
und/oder Migräne. Alle Daten bleiben **verschlüsselt auf deinen Geräten** – ohne Server, ohne Cloud,
ohne Konto und ohne Werbung. Netzwerkzugriff erfolgt nur optional und verschlüsselt im eigenen WLAN
zwischen zwei gekoppelten Geräten.

## Funktionen

| Bereich | Was die App kann |
|---|---|
| Erfassen | Befinden (5 Gesichter), 37 Symptome in 7 Gruppen, Stärke leicht/mittel/stark, Körperseite, Schub-Markierung, Notiz |
| Migräne/Kopfschmerz | Schmerz 0–10, Ort, Aura, Übelkeit, Licht-/Lärmempfindlichkeit, Dauer, Akutmedikament und Wirkung; Schnellknopf „Attacke erfassen“ |
| Spracheingabe | Einfach erzählen. Der Text wird **auf dem Gerät** ausgewertet und füllt Symptome, Stärke, Seite, Schlaf, Auslöser, Schmerzskala („7 von 10“) automatisch aus. Deutsch (inkl. Schweizer Wendungen), Englisch, Französisch, Italienisch. Verneinungen („kein Schwindel“) werden erkannt. |
| Medikamente & Plan | Eigene Medikamentenliste (mit Schweizer Suchliste), Menge und Häufigkeit; tägliche Medikamente stehen automatisch drin (nur Ausgelassenes antippen), wöchentliche und monatliche erst nach dem Antippen |
| Weitere Angaben | Müdigkeit 1–5, Schlafdauer und -qualität, 13 mögliche Auslöser |
| Ansichten | Heute (mit 7-Tage-Streifen), Monatskalender mit **Spritzen-Symbol** für regelmässige Spritzen-Medikamente (z. B. 1× pro Monat) und Filter **„Nur Kopfweh“**, **Jahresansicht** (365 Kästchen), Übersicht mit Befindenskurve, häufigsten Symptomen und Auslösern |
| Export | **PDF** (Arztbericht mit Jahresstreifen), **Excel** (.xlsx mit Filter + eigenem Symptom-Blatt), **Word** (.docx), **CSV** |
| WLAN-Abgleich | Optional: zwei eigene Geräte einmal per QR-Code koppeln und Einträge direkt sowie AES-256-GCM-verschlüsselt im eigenen WLAN abgleichen (kein Server, kein Mobilfunk) |
| Erinnerungen | Tägliches Pop-up (nur wenn noch kein Eintrag), „in 1 Stunde“-Knopf, Medikamenten-Erinnerung, übersteht Neustart |
| Darstellung | Hell (warmes Papierweiss), Dunkel, **Ruhemodus** für Migränetage, Katzen-Modus (hell und dunkel), hoher Kontrast, grössere Schrift |
| Sprache | Folgt automatisch der Handysprache (DE/EN/FR/IT), eigene App-Sprache wählbar (Android 13+) |
| Sicherheit | AES-256-Datenbank, Schlüssel im Hardware-Keystore, App-Sperre (Fingerabdruck/Gesicht/PIN), standardmässig blockierte Screenshots (`FLAG_SECURE`), keine Cloud-Sicherung, verschlüsselte Sicherungsdatei mit Passwort, „Alle Daten löschen“ |

## Testversion herunterladen

Die aktuelle Testversion (`Ruhepol-test.apk`) und das Play-Bundle (`Ruhepol-play.aab`) liegen im Pre-Release [test-build](https://github.com/Momik-jpg/ms-tagebuch/releases/tag/test-build).

## Technik

- Kotlin, Jetpack Compose, Material 3, minSdk 26 (Android 8), targetSdk 36 (Android 16, Pflicht für Google Play seit 31.08.2026)
- SQLCipher 4 (AES-256) für die Datenbank, Android Keystore (TEE/StrongBox) für den Schlüssel
- Keine Fremd-SDKs für Werbung, Analyse oder Absturzberichte
- Exporte ohne Zusatzbibliotheken (PdfDocument, OOXML direkt erzeugt)

Dokumentation: [docs/SICHERHEIT.md](docs/SICHERHEIT.md) · [docs/PLAY-STORE.md](docs/PLAY-STORE.md) · [docs/VEROEFFENTLICHUNG.md](docs/VEROEFFENTLICHUNG.md)

## Bauen

```bash
./gradlew testDebugUnitTest assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Jeder Pull Request wird von GitHub Actions gebaut; die fertige APK liegt dann unter
"Actions → Lauf → Artifacts → ruhepol-debug-apk" sowie im Pre-Release `test-build`.

## Hinweis

Ruhepol ist ein persönliches Tagebuch und **kein Medizinprodukt**. Es stellt keine Diagnosen
und ersetzt keine ärztliche Beratung.
