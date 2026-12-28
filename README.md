# SonnenPlatz

![Platform](https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)
![Min API](https://img.shields.io/badge/API-24%2B-2EA44F)
![License](https://img.shields.io/badge/license-MIT-blue)

SonnenPlatz ist eine datensparsame Android-App aus Kotlin und Jetpack Compose. Sie kombiniert Fenster-Ausrichtung, Horizontwinkel, Live-Lichtsensor, Kameransicht und astronomische Sonnenbahnen zu einem Alltagswerkzeug für Wohnungen und Balkone.

[MIT-Lizenz](LICENSE)

**Tags:** `android` `kotlin` `jetpack-compose` `offline-app` `privacy` `solar-energy` `sustainability` `camera` `plant-care` `balkonkraftwerk`

## Screenshots

Die Screenshot-Galerie wird in [docs/screenshots](docs/screenshots) gesammelt.

> Die App liefert orientierende Modellwerte. Die Sonnen-, Pflanzen-, Wohnungs- und Balkon-Solarberechnungen ersetzen keine bautechnische oder fachliche Einzelfallprüfung. Details stehen in [KNOWN_LIMITATIONS.md](KNOWN_LIMITATIONS.md).

## Funktionen

- **Fenster- & Balkon-Peiler:** Live-Sensor-Peilung (Kompass + Neigungswinkel der Dachkante) sowie manuelle Feinjustierung mit Himmels- & Fensterkuppel.
- **Kamera-Overlay (Live-Sicht):** Projiziert Sonnenbögen (Heute, 21. Juni, 21. Dez), Dachkanten-Horizont und Blend-Zeiten live über das Kamerabild.
- **Tageszeit- & Jahreszeiten-Simulation:** 24h-Sonnenverlauf für *Heute*, *21. Juni*, *21. März* und *21. Dezember* plus interaktives 12-Monats-Sonnenprofil.
- **Schreibtisch & Monitor-Blendung:** Erkennt flach einfallende Sonnenstunden mit Blendrisiko und gibt konkrete Tipps zur Schreibtisch-Ausrichtung.
- **Zimmerpflanzen- & Abstands-Match:** Bewertet 10 gängige Zimmer- und Balkonpflanzen inklusive empfohlenem Fensterabstand und Live-Lux-Einordnung.
- **Balkon-Solar & Wohnungs-Check:** Schätzt das relative Jahrespotenzial für ein Balkonkraftwerk (800 Wp) und liefert ein Wohnungs-Lichturteil.
- **Spot A vs. Spot B Vergleich & Export:** Zwei Fenster oder Räume direkt vor Ort sichern, vergleichen und den kompletten Besichtigungs-Bericht samt 12-Monats-Grafik als **PDF oder PNG-Bild** teilen.
- **Komplett offline & ohne Konto:** Keine Werbung, kein Tracking, keine Standort-Berechtigung erforderlich.

## Voraussetzungen

- Android Studio mit JDK 21
- Android SDK Platform 37
- Ein Android-Gerät oder Emulator mit mindestens API 24
- Kameraberechtigung für die Live-Kameraansicht

Die Standortberechtigung wird nicht verwendet. Sensordaten und Einstellungen bleiben lokal auf dem Gerät.

## Projekt auschecken und bauen

### Windows

```powershell
git clone https://github.com/tukori/sonnenplatz.git
cd sonnenplatz
$env:ANDROID_HOME="$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat assembleDebug
```

### macOS/Linux

```bash
git clone https://github.com/tukori/sonnenplatz.git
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

Ein Release wird nur signiert, wenn diese Umgebungsvariablen gesetzt sind:

```text
KEYSTORE_PATH=/path/to/upload.jks
STORE_PASSWORD=...
KEY_ALIAS=upload
KEY_PASSWORD=...
```

## Unterstützung

Wenn dir **SonnenPlatz** hilft und du die Weiterentwicklung freiwillig unterstützen möchtest:

- [Buy Me a Coffee – tukori](https://buymeacoffee.com/tukori)

## Projektinformationen

- [Datenschutzerklärung](PRIVACY.md)
- [Mitwirken](CONTRIBUTING.md)
- [Roadmap](ROADMAP.md)
- [Bekannte Grenzen](KNOWN_LIMITATIONS.md)
