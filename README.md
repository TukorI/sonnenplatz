# SonnenPlatz

![Platform](https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white)
![Version](https://img.shields.io/badge/version-1.1.0-F29E2E)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)
![Min API](https://img.shields.io/badge/API-24%2B-2EA44F)
![License](https://img.shields.io/badge/license-MIT-blue)

SonnenPlatz ist eine 100 % freie, quelloffene und datensparsame Android-App aus Kotlin und Jetpack Compose. Sie kombiniert Fenster-Ausrichtung, Horizontwinkel, Balkon-Überhang, Live-Lichtsensor, Kameraansicht und astronomische Sonnenbahnen zu einem Alltagswerkzeug für Wohnungen und Balkone — komplett offline, ohne Internet-Berechtigung, ohne Werbung, ohne Tracking und ohne Benutzerkonto unter der [MIT-Lizenz](LICENSE) (`app.sonnenplatz`).

**Tags:** `android` `kotlin` `jetpack-compose` `privacy` `solar-energy` `sustainability` `camera` `plant-care` `balkonkraftwerk` `f-droid` `foss`

## Screenshots

| Peiler | Schreibtisch & 12-Monats-Profil | Pflanzen-Match |
| :---: | :---: | :---: |
| ![Peiler](docs/screenshots/01-scanner.png) | ![Blend-Check](docs/screenshots/02-desk-glare-heatmap.png) | ![Pflanzen](docs/screenshots/03-houseplants.png) |

| Balkon-Solar | Spot A vs. Spot B | Berichtsexport (PDF/PNG) |
| :---: | :---: | :---: |
| ![Balkon-Solar](docs/screenshots/04-balcony-solar.png) | ![Vergleich](docs/screenshots/05-spot-compare.png) | ![Bericht](docs/screenshots/06-export-report.png) |

<p align="center">
  <img src="docs/screenshots/07-camera-overlay.png" width="260" alt="Kamera-Overlay (Live-Sicht)" /><br />
  <sub><b>Kamera-Overlay (Live-Sicht)</b></sub>
</p>

Store-Grafiken (`icon.png`, `featureGraphic.png` sowie DE/EN-Screenshots `1.png`–`7.png`) liegen in `fastlane/metadata/android/` und in [docs/screenshots](docs/screenshots) (Übersicht in [docs/screenshots/README.md](docs/screenshots/README.md)).

> Die App liefert orientierende Modellwerte. Die Sonnen-, Pflanzen-, Wohnungs- und Balkon-Solarberechnungen ersetzen keine bautechnische oder fachliche Einzelfallprüfung. Details stehen in [KNOWN_LIMITATIONS.md](KNOWN_LIMITATIONS.md).

## Funktionsumfang (Vollständig & Offline)

Alle Funktionen sind direkt ab Installation uneingeschränkt enthalten — ohne Abo, ohne Freischaltcode und ohne Konto:

- **Fenster- & Balkon-Peiler:** Live-Sensor-Peilung (Kompass inkl. Offline-Nord-Deklination via `GeomagneticField` + Dachkanten-Neigung), automatische Kompass-Unruhe-Warnung mit 8er-Kalibrierungstipp, **Balkon-Überhang / Loggia (`40°–90°`)**, Sonnenauf-/-untergang & Maximalhöhe sowie manuelle Feinjustierung mit Himmels- & Fensterkuppel und direktem Horizont-Editor.
- **Standort & Koordinaten ohne GPS:** 39 Städte (DACH, Europa & weltweit) mit Sofortsuche, exakten IANA-Zeitzonen (`java.time.ZoneId` inkl. Sommer-/Winterzeit) sowie manuellen Breiten- (`-60°..70°`) und Längengrad-Reglern (`-180°..180°`) inkl. Südhalbkugel-Berücksichtigung.
- **Kamera-Overlay (Live-Sicht) & AR-Schnappschuss:** Projiziert Sonnenbögen (Heute, 21. Juni, 21. Dez) mit dynamischem Kamera-Sichtfeld (FOV aus Camera2-Sensordaten), Dachkanten-Horizont, Loggia-Überhang, **Wasserwaage**, **Einfrieren**-Funktion, **individuellem Horizont-Profil (`+ Horizont`)** und Blend-Zeiten live über das Kamerabild. Es erfolgt keine automatische Speicherung — nur beim aktiven Tippen auf *Foto* wird ein lokaler Schnappschuss im Cache erzeugt.
- **Tageszeit- & Jahreszeiten-Simulation:** Interaktive Tageszeit-Simulation (04:00–22:00 Uhr) für *Heute*, *21. Juni*, *21. März* und *21. Dezember* plus klickbares, TalkBack-freundliches 12-Monats-Sonnenprofil.
- **Schreibtisch & Monitor-Blendung:** Erkennt flach einfallende Sonnenstunden mit Blendrisiko und gibt konkrete Tipps zur Schreibtisch-Ausrichtung.
- **Zimmerpflanzen & eigene Profile:** Bewertet 10 gängige Zimmer- und Balkonpflanzen mit Filtern (*Haustierfreundlich*, *Pflegeleicht*), Fensterabstand und Live-Luxmeter-Einordnung; plus Anlegen von bis zu 100 eigenen Pflanzenprofilen mit individuellem Lichtbedarf.
- **Balkon-Solar-Rechner (PV 2.0):** Physikalisches Clear-Sky-Einstrahlungsmodell (Direkt-/Diffusanteil, Peak `W/m²`, Tagesdosis `kWh/m²`, Optimalneigung), frei anpassbare Modulleistung (`400`, `800`, `1200`, `2000 Wp`), Neigungswinkel (`0°–90°`) und Strompreis (`€/kWh`) samt 12-Monats-Ertragsgrafik (`kWh`) und jährlicher Ersparnis (`€/Jahr`).
- **Spot A vs. Spot B & Orts-Speicher:** Zwei Fenster oder Räume direkt vor Ort sichern, vergleichen, nach Wohnung oder Projekt gruppieren und bis zu 200 Räume dauerhaft mit Notizen, Horizontprofil & Besichtigungs-Checkliste ablegen.
- **Mehrseitiger PDF- & PNG-Berichtsexport:** Besichtigungsberichte inkl. 12-Monats-Grafik, Spot A vs. B Vergleich, gruppierter Wohnungsübersicht (Seite 2 im PDF), optionalem AR-Fotoanhang und anpassbarem Berichtskopf (Titel, Adresse, Notizen, Checkliste) direkt als PDF oder PNG teilen.
- **Home-Screen-Widget, JSON-Backup & Einstellungen:** Kompaktes Widget (*SonnenPlatz Heute*), 3-schrittige Einführung beim ersten Start sowie Einstellungs-Menü mit direkter Sprachwahl (System / DE / EN), lokalem JSON-Backup (Export/Import via SAF) und Komplett-Reset.

## Voraussetzungen

- Android Studio mit JDK 21 (Gradle 9.3.1, AGP 9.1.1, Kotlin 2.4.21)
- Android SDK Platform 37
- Ein Android-Gerät oder Emulator mit mindestens API 24
- Kameraberechtigung (optional) für die Live-Kameraansicht
- **Keine `INTERNET`-Berechtigung**, keine Standortberechtigung. Alle Sensordaten und Berechnungen bleiben 100 % lokal auf dem Gerät.

## Projekt auschecken und bauen

### Windows

```powershell
git clone https://github.com/TukorI/sonnenplatz.git
cd sonnenplatz
$env:ANDROID_HOME="$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat assembleDebug
```

### macOS/Linux

```bash
git clone https://github.com/TukorI/sonnenplatz.git
cd sonnenplatz
export ANDROID_HOME="$ANDROID_SDK_ROOT"
./gradlew assembleDebug
```

Die fertige APK wird nach `app/build/outputs/apk/debug/app-debug.apk` geschrieben.

## Tests & Linting

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
```

Auf Windows:

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat lintDebug
```

## Release-Build

Für einen signierten Release-Build setze folgende Umgebungsvariablen:

```text
KEYSTORE_PATH=/path/to/upload.jks
STORE_PASSWORD=...
KEY_ALIAS=upload
KEY_PASSWORD=...
```

und führe aus:

```bash
./gradlew assembleRelease
```

Die signierte APK wird unter `app/build/outputs/apk/release/app-release.apk` abgelegt.

Für automatische, signierte Releases in GitHub Actions (`release.yml`) lege folgende **Repository Secrets** an:

- `KEYSTORE_BASE64` — Base64-codierte `.jks`-Keystore-Datei (z. B. `base64 -w 0 upload.jks`)
- `STORE_PASSWORD` — Passwort des Keystores
- `KEY_ALIAS` — Alias des Schlüssels (optional, Standard: `upload`)
- `KEY_PASSWORD` — Passwort des Schlüssels

Der Workflow erstellt pro Git-Tag (`v*`) automatisch das Release-Asset:
- **Mit Keystore-Secrets:** `SonnenPlatz-<tag>.apk`
- **Ohne Keystore-Secrets (Fallback):** `SonnenPlatz-<tag>-debug.apk`

## Unterstützung

Wenn dir **SonnenPlatz** hilft und du die Weiterentwicklung freiwillig unterstützen möchtest:

- [Buy Me a Coffee – tukori](https://buymeacoffee.com/tukori)

## Projektinformationen

- [Changelog](CHANGELOG.md)
- [Datenschutzerklärung (DE/EN)](PRIVACY.md)
- [Nutzungsbedingungen (DE/EN)](TERMS.md)
- [GitHub Release & F-Droid-Checkliste](docs/FDROID_RELEASE.md)
- [Community-Launch-Texte](docs/LAUNCH_POSTS.md)
- [Mitwirken](CONTRIBUTING.md)
- [Roadmap](ROADMAP.md)
- [Bekannte Grenzen](KNOWN_LIMITATIONS.md)
