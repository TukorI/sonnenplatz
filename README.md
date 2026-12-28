# SonnenPlatz

![Platform](https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)
![Min API](https://img.shields.io/badge/API-24%2B-2EA44F)
![License](https://img.shields.io/badge/license-MIT-blue)

SonnenPlatz ist eine datensparsame Android-App aus Kotlin und Jetpack Compose. Sie kombiniert Fenster-Ausrichtung, Horizontwinkel, Live-Lichtsensor, Kameraansicht und astronomische Sonnenbahnen zu einem Alltagswerkzeug für Wohnungen und Balkone.

[MIT-Lizenz](LICENSE)

**Tags:** `android` `kotlin` `jetpack-compose` `offline-app` `privacy` `solar-energy` `sustainability` `camera` `plant-care` `balkonkraftwerk`

## Screenshots

Die Screenshot-Galerie wird in [docs/screenshots](docs/screenshots) gesammelt.

> Die App liefert orientierende Modellwerte. Die Sonnen-, Pflanzen-, Wohnungs- und Balkon-Solarberechnungen ersetzen keine bautechnische oder fachliche Einzelfallprüfung. Details stehen in [KNOWN_LIMITATIONS.md](KNOWN_LIMITATIONS.md).

## Funktionen

- **Fenster- & Balkon-Peiler:** Live-Sensor-Peilung (Kompass + Neigungswinkel der Dachkante), automatische Kompass-Unruhe-Warnung mit 8er-Kalibrierungstipp sowie manuelle Feinjustierung mit Himmels- & Fensterkuppel.
- **Standort & Koordinaten ohne GPS:** 39 Städte (DACH, Europa & weltweit) mit Sofortsuche sowie manuelle Breitengrad- (`-60°..70°`) und Längengrad-Regler (`-180°..180°`) inkl. Südhalbkugel- und lokaler Zeitzonen-Berücksichtigung.
- **Kamera-Overlay (Live-Sicht):** Projiziert Sonnenbögen (Heute, 21. Juni, 21. Dez), Dachkanten-Horizont, **Wasserwaage**, **Einfrieren**-Funktion, **individuelles Horizont-Profil (`+ Horizont`)** und Blend-Zeiten live über das Kamerabild.
- **Tageszeit- & Jahreszeiten-Simulation:** Interaktive Tageszeit-Simulation (04:00–22:00 Uhr) für *Heute*, *21. Juni*, *21. März* und *21. Dezember* plus klickbares, TalkBack-freundliches 12-Monats-Sonnenprofil.
- **Schreibtisch & Monitor-Blendung:** Erkennt flach einfallende Sonnenstunden mit Blendrisiko und gibt konkrete Tipps zur Schreibtisch-Ausrichtung.
- **Zimmerpflanzen- & Abstands-Match:** Bewertet 10 gängige Zimmer- und Balkonpflanzen inklusive Suche, Filtern (*Haustierfreundlich*, *Pflegeleicht*), Fensterabstand und Live-Lux-Einordnung.
- **Balkon-Solar & Wohnungs-Check:** Schätzt das relative Jahrespotenzial für ein Balkonkraftwerk (800 Wp) und liefert ein Wohnungs-Lichturteil.
- **Spot A vs. Spot B Vergleich & Export:** Zwei Fenster oder Räume direkt vor Ort sichern, vergleichen und den kompletten Besichtigungs-Bericht samt 12-Monats-Grafik als **PDF oder PNG-Bild** teilen.
- **Home-Screen-Widget, Onboarding & Einstellungen:** Kompaktes Widget (*SonnenPlatz Heute*), 3-schrittige Einführung beim ersten Start sowie Einstellungs-Menü mit direkter Sprachwahl (System / DE / EN) und Komplett-Reset.
- **Komplett offline & ohne Konto:** Keine Werbung, kein Tracking, keine `INTERNET`- oder Standort-Berechtigung erforderlich.

## Voraussetzungen

- Android Studio mit JDK 21
- Android SDK Platform 37
- Ein Android-Gerät oder Emulator mit mindestens API 24
- Kameraberechtigung für die Live-Kameraansicht

Die Standortberechtigung wird nicht verwendet. Sensordaten und Einstellungen bleiben lokal auf dem Gerät.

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

Die APK wird nach `app/build/outputs/apk/debug/app-debug.apk` geschrieben. Für den ersten Build sollte Android Studio den passenden SDK-Pfad gesetzt haben oder `local.properties` enthalten:

```properties
sdk.dir=/absolute/path/to/Android/Sdk
```

Ein Debug-Keystore und eine `google-services.json` sind für einen frischen Checkout nicht erforderlich. Firebase und externe API-Schlüssel werden nicht verwendet.

## Tests

```bash
./gradlew testDebugUnitTest
```

Auf Windows:

```powershell
.\gradlew.bat testDebugUnitTest
```

## Release-Build

Ein lokaler Release wird nur signiert, wenn diese Umgebungsvariablen gesetzt sind:

```text
KEYSTORE_PATH=/path/to/upload.jks
STORE_PASSWORD=...
KEY_ALIAS=upload
KEY_PASSWORD=...
```

Für automatische, signierte Releases in GitHub Actions (`release.yml`) lege folgende **Repository Secrets** an:

- `KEYSTORE_BASE64` — Base64-codierte `.jks`-Keystore-Datei (z. B. `base64 -w 0 upload.jks`)
- `STORE_PASSWORD` — Passwort des Keystores
- `KEY_ALIAS` — Alias des Schlüssels (optional, Standard: `upload`)
- `KEY_PASSWORD` — Passwort des Schlüssels

Sind diese Secrets noch nicht hinterlegt, erstellt der Workflow automatisch eine Debug-APK (`SonnenPlatz-<tag>-debug.apk`) als Fallback.

Optionale Pro-Funktionen (konfigurierbares Balkonkraftwerk mit €/Jahr-Schätzung, erweiterte Speicherplätze mit Notizen/Checkliste, eigene Pflanzenprofile und anpassbare PDF-/Bild-Berichtsköpfe) sind im Standard-Release ausgeblendet und können bei Bedarf beim Build über `-PproFeatures=true` aktiviert werden:

```bash
./gradlew assembleRelease -PproFeatures=true
```

## Unterstützung

Wenn dir **SonnenPlatz** hilft und du die Weiterentwicklung freiwillig unterstützen möchtest:

- [Buy Me a Coffee – tukori](https://buymeacoffee.com/tukori)

## Projektinformationen

- [Changelog](CHANGELOG.md)
- [Datenschutzerklärung (DE/EN)](PRIVACY.md)
- [GitHub Release & F-Droid-Checkliste](docs/FDROID_RELEASE.md)
- [Google Play Store Checkliste](docs/PLAY_STORE_CHECKLIST.md)
- [Community-Launch-Texte](docs/LAUNCH_POSTS.md)
- [Mitwirken](CONTRIBUTING.md)
- [Roadmap](ROADMAP.md)
- [Bekannte Grenzen](KNOWN_LIMITATIONS.md)
