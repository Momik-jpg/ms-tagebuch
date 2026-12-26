# Sicherheits- und Datenschutzkonzept

Grundsatz: **Kein Server, keine Cloud.** Ruhepol speichert alles verschlüsselt auf dem Gerät; Netzwerkzugriff erfolgt ausschliesslich lokal im eigenen WLAN zwischen zwei aktiv per QR-Code gekoppelten Geräten.

## Massnahmen (angelehnt an OWASP MASVS v2)

| MASVS | Massnahme | Wo im Code |
|---|---|---|
| STORAGE-1 | Datenbank mit SQLCipher verschlüsselt (AES-256-CBC + HMAC-SHA512 pro Seite) | `data/Database.kt` |
| STORAGE-1 | 256-Bit-Zufallsschlüssel, umhüllt mit AES-256-GCM-Schlüssel im Android Keystore (StrongBox falls vorhanden, sonst TEE), nicht exportierbar | `security/KeyManager.kt` |
| STORAGE-2 | `allowBackup=false`, `dataExtractionRules` schliessen alles aus: keine Google-Cloud-Sicherung, keine Geräteübertragung | `AndroidManifest.xml`, `res/xml/data_extraction_rules.xml` |
| STORAGE-2 | Einstellungen (DataStore) enthalten keine Gesundheitsdaten; Schlüsseldatei in `noBackupFilesDir` | `data/Settings.kt` |
| STORAGE-2 | `PRAGMA secure_delete` überschreibt gelöschte Inhalte | `data/Database.kt` |
| CRYPTO-1/2 | Nur Standardalgorithmen (AES-256-GCM, PBKDF2-HMAC-SHA256 mit 310 000 Runden), `SecureRandom`, keine eigenen Krypto-Verfahren | `security/BackupCrypto.kt`, `sync/SyncCrypto.kt` |
| AUTH-2 | Optionale App-Sperre mit BiometricPrompt (stark) oder Geräte-PIN; erneute Sperre nach 60 s im Hintergrund; Ausschalten nur nach Authentifizierung | `MainActivity.kt` |
| NETWORK-1 | **Kein Server, keine Cloud:** Netzwerk-Berechtigungen (`INTERNET`, `ACCESS_NETWORK_STATE`, `CHANGE_NETWORK_STATE`, `FOREGROUND_SERVICE_CONNECTED_DEVICE`) dienen ausschliesslich dem optionalen Direkt-Abgleich zweier gekoppelter Geräte im lokalen WLAN. `ServerSocket` bindet nur an die lokale IPv4-WLAN-Schnittstelle (`NetworkCapabilities.TRANSPORT_WIFI`, nie Mobilfunk). Geräteerkennung lokal per mDNS (`_ruhepol._tcp.`) ohne Personendaten im Dienstnamen, Ende-zu-Ende-Verschlüsselung mit AES-256-GCM und richtungsgebundenem AAD (`RPS2-c` / `RPS2-s`). CI prüft die gebaute APK gegen eine feste Positivliste erlaubter Berechtigungen. | `sync/SyncService.kt`, `sync/SyncCrypto.kt`, `.github/workflows/android.yml` |
| PLATFORM-1 | Alle Receiver nicht exportiert (ausser Boot-Receiver mit System-Aktionen); PendingIntents `FLAG_IMMUTABLE` | `reminder/` |
| PLATFORM-3 | `FLAG_SECURE` (und `setRecentsScreenshotEnabled(false)` ab Android 13) ist standardmässig aktiv: keine Screenshots, keine Vorschau im App-Wechsler, kein Screen-Recording. In den Einstellungen bewusst erlaubbar; während aktiver App-Sperre bleibt der Schutz aber immer erzwungen. | `MainActivity.kt` |
| PLATFORM-3 | Benachrichtigungen ohne Gesundheitsinhalt, Sichtbarkeit "privat" auf dem Sperrbildschirm | `reminder/Reminders.kt` |
| CODE-1 | targetSdk 36, aktuelle Bibliotheken | `app/build.gradle.kts` |
| CODE-4 | Release mit R8 (Minify), Debug-Logs entfernt | `proguard-rules.pro` |
| PRIVACY-1 | Minimale Berechtigungen: Mikrofon (nur Spracheingabe auf Knopfdruck, mit Vorab-Hinweis), Benachrichtigungen & Boot (lokale Erinnerungen), Biometrie (App-Sperre), Kamera (`required="false"`, nur einmaliger QR-Scan bei Kopplung), lokales Netzwerk & Vordergrunddienst `connectedDevice` (nur bei aktiver WLAN-Kopplung) | `AndroidManifest.xml` |
| PRIVACY-2 | Keine Tracker, keine Werbe-ID, keine Analyse, kein Konto | – |
| PRIVACY-3 | Einwilligung beim ersten Start, Datenschutzerklärung in der App (4 Sprachen) | `ui/screens/OtherScreens.kt` |
| PRIVACY-4 | Nutzerkontrolle: Ansehen, Ändern, Exportieren, verschlüsselte Sicherung, Kopplung aufheben, vollständiges Löschen inkl. Schlüssel | `ui/screens/SettingsScreen.kt`, `ui/screens/SyncScreen.kt` |

## Geräte-Abgleich im eigenen WLAN (optional)

- **Kopplung per QR-Code:** Einmaliger Code (12 Zeichen) wird mit PBKDF2-HMAC-SHA256 (310 000 Runden, zufälliges Salz) zu einem AES-256-GCM-Schlüssel abgeleitet (`sync/SyncCrypto.kt`). Nur gekoppelte Geräte können kommunizieren.
- **Lokaler Austausch:** Der Vordergrunddienst (`sync/SyncService.kt`, Typ `connectedDevice`) läuft nur bei aktiver Kopplung, sucht das Partnergerät im selben WLAN über mDNS (`_ruhepol._tcp.`) und tauscht Daten direkt über die lokale IPv4-WLAN-Adresse aus (nie über Mobilfunk oder Server).
- **Zusammenführen ohne Datenverlust:** Einträge und Medikamente tragen zufällige Kennungen (`uid`) und Zeitstempel (`updated`); Löschungen werden als Tombstones abgeglichen (`sync/SyncMerge.kt`).
- **Schlüsselspeicherung & Beenden:** Der Kopplungsschlüssel liegt verschlüsselt in der SQLCipher-Datenbank (`Repository.pair()`). Der Abgleich lässt sich jederzeit über „Kopplung aufheben“ oder „Alle Daten löschen“ beenden.

## Spracheingabe

- Mikrofon nur aktiv, solange der Knopf gedrückt/aktiv ist.
- Android 12+: `createOnDeviceSpeechRecognizer` → Audio bleibt auf dem Gerät.
- Ältere Geräte: Systemdienst mit `EXTRA_PREFER_OFFLINE`. Falls dieser online arbeitet, geschieht das im
  Spracherkennungsdienst des Systems (nicht in Ruhepol). Das wird in der Datenschutzerklärung offen gesagt,
  und die App zeigt nach der Erkennung an, ob direkt auf dem Gerät erkannt wurde.
- Ruhepol speichert nie Audio. Die Auswertung (`voice/SpeechParser.kt`) ist regelbasiert und läuft lokal.

## Bekannte Grenzen und Empfehlungen

1. **Exporte sind unverschlüsselt** (PDF/Excel/Word müssen für Ärztinnen und Ärzte lesbar sein). Die App warnt davor.
2. **Gerät ohne Displaysperre**: Dann kann die App-Sperre nicht aktiviert werden; die Daten bleiben verschlüsselt,
   aber wer das entsperrte Handy hat, kann die App öffnen. Empfehlung in der App: Displaysperre einrichten.
3. **Gerootete Geräte**: Keystore-Schutz kann umgangen werden. Bewusst keine Root-Erkennung (leicht umgehbar, schlechte UX).
4. **Verlust des Handys ohne Sicherung** = Datenverlust (es gibt absichtlich keine Cloud). Die App bietet verschlüsselte Sicherungsdateien und den optionalen WLAN-Abgleich auf ein zweites eigenes Gerät.
5. Vor einer Veröffentlichung empfohlen: unabhängiger Penetrationstest nach OWASP MASTG und Prüfung der
   Datenschutzerklärung durch eine Fachperson.
