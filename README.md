# SonnenPlatz

![Platform](https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)
![Min API](https://img.shields.io/badge/API-24%2B-2EA44F)
![License](https://img.shields.io/badge/license-MIT-blue)

SonnenPlatz ist eine datensparsame Android-App aus Kotlin und Jetpack Compose. Sie kombiniert Fenster-Ausrichtung, Horizontwinkel, Live-Lichtsensor, Kameraansicht und astronomische Sonnenbahnen zu einem Alltagswerkzeug für Wohnungen und Balkone.

[MIT-Lizenz](LICENSE)

**Tags:** `android` `kotlin` `jetpack-compose` `privacy` `solar-energy` `sustainability` `camera` `plant-care` `balkonkraftwerk`

## Screenshots

| Peiler | Schreibtisch & 12-Monats-Profil | Pflanzen-Match |
| :---: | :---: | :---: |
| ![Peiler](docs/screenshots/01-scanner.png) | ![Blend-Check](docs/screenshots/02-desk-glare-heatmap.png) | ![Pflanzen](docs/screenshots/03-houseplants.png) |

| Balkon-Solar | Spot A vs. Spot B | Berichtsexport (PDF/PNG) |
| :---: | :---: | :---: |
| ![Balkon-Solar](docs/screenshots/04-balcony-solar.png) | ![Vergleich](docs/screenshots/05-spot-compare.png) | ![Bericht](docs/screenshots/06-export-report.png) |

![Kamera-Overlay](docs/screenshots/07-camera-overlay.png)

Weitere Store-Grafiken (`icon.png`, `featureGraphic.png` sowie DE/EN-Screenshots) liegen in [docs/screenshots](docs/screenshots) und `fastlane/metadata/android/`.

> Die App liefert orientierende Modellwerte. Die Sonnen-, Pflanzen-, Wohnungs- und Balkon-Solarberechnungen ersetzen keine bautechnische oder fachliche Einzelfallprüfung. Details stehen in [KNOWN_LIMITATIONS.md](KNOWN_LIMITATIONS.md).

## Funktionen (Free vs. Pro)

### Kostenlos enthalten (ohne Konto & ohne GPS)
- **Fenster- & Balkon-Peiler:** Live-Sensor-Peilung (Kompass + Neigungswinkel der Dachkante), automatische Kompass-Unruhe-Warnung mit 8er-Kalibrierungstipp sowie manuelle Feinjustierung mit Himmels- & Fensterkuppel.
- **Standort & Koordinaten ohne GPS:** 39 Städte (DACH, Europa & weltweit) mit Sofortsuche sowie manuelle Breitengrad- (`-60°..70°`) und Längengrad-Regler (`-180°..180°`) inkl. Südhalbkugel- und lokaler Zeitzonen-Berücksichtigung.
- **Kamera-Overlay (Live-Sicht):** Projiziert Sonnenbögen (Heute, 21. Juni, 21. Dez), Dachkanten-Horizont, **Wasserwaage**, **Einfrieren**-Funktion, **individuelles Horizont-Profil (`+ Horizont`)** und Blend-Zeiten live über das Kamerabild.
- **Tageszeit- & Jahreszeiten-Simulation:** Interaktive Tageszeit-Simulation (04:00–22:00 Uhr) für *Heute*, *21. Juni*, *21. März* und *21. Dezember* plus klickbares, TalkBack-freundliches 12-Monats-Sonnenprofil.
- **Schreibtisch & Monitor-Blendung:** Erkennt flach einfallende Sonnenstunden mit Blendrisiko und gibt konkrete Tipps zur Schreibtisch-Ausrichtung.
- **Zimmerpflanzen- & Abstands-Match:** Bewertet 10 gängige Zimmer- und Balkonpflanzen inklusive Suche, Filtern (*Haustierfreundlich*, *Pflegeleicht*), Fensterabstand und Live-Lux-Einordnung.
- **Balkon-Solar (800 Wp) & Wohnungs-Check:** Schätzt das relative Jahrespotenzial für ein 800-Wp-Balkonkraftwerk und liefert ein Wohnungs-Lichturteil.
- **Spot A vs. Spot B & Orts-Speicher (bis 2 Orte):** Zwei Fenster oder Räume direkt vor Ort sichern, vergleichen und bis zu 2 Spots dauerhaft mit Notizen & Besichtigungs-Checkliste ablegen.
- **Home-Screen-Widget, Onboarding & Einstellungen:** Kompaktes Widget (*SonnenPlatz Heute*), 3-schrittige Einführung beim ersten Start sowie Einstellungs-Menü mit direkter Sprachwahl (System / DE / EN) und Komplett-Reset.

### SonnenPlatz Pro (Monats- oder Jahresabo via Google Play & RevenueCat)
- **Unbegrenzter Orts-Speicher:** Beliebig viele Wohnungen, Räume oder Fenster mit Notizen & Checkliste sichern.
- **PDF- & PNG-Berichtsexport:** Komplette Besichtigungsberichte inkl. 12-Monats-Grafik, Spot A vs. B Vergleich und eigenem Berichtskopf teilen.
- **Erweiterter PV-Rechner (€/Jahr) & eigene Pflanzenprofile:** Wattpeak (`Wp`), Modulneigung und Strompreis (`€/kWh`) anpassen sowie eigene Zimmer- und Balkonpflanzen anlegen.
- **Kein Login nötig:** Abo-Prüfung und *„Käufe wiederherstellen“* laufen über RevenueCat mit anonymen App-User-IDs (`$RCAnonymousID`). Keine Werbung, kein Tracking, keine Standortberechtigung.

## Voraussetzungen

- Android Studio mit JDK 21
- Android SDK Platform 37
- Ein Android-Gerät oder Emulator mit mindestens API 24
- Kameraberechtigung (optional) für die Live-Kameraansicht
- `INTERNET`-Berechtigung ausschließlich in der Google-Play-Variante für Billing/RevenueCat (**FOSS-Build `-PfossBuild=true` hat keine `INTERNET`-Berechtigung und kein Coil/OkHttp**)

Die Standortberechtigung wird nicht verwendet. Sensordaten und gespeicherte Orte bleiben lokal auf dem Gerät.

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

Die APK wird nach `app/build/outputs/apk/debug/app-debug.apk` geschrieben.

### RevenueCat / Pro-Integration konfigurieren

Für produktive Google-Play-Käufe wird der öffentliche **RevenueCat Android Public SDK Key** über Umgebungsvariablen (z. B. im **AI Studio Secrets-Panel**, in GitHub Actions Secrets oder lokal in `.env` gemäß `.env.example`) als `REVENUECAT_ANDROID_API_KEY` bereitgestellt:

```text
REVENUECAT_ANDROID_API_KEY=goog_...
```

- **Ohne API-Key im Debug-Build:** Läuft automatisch im lokalen Test-Modus (Paywall öffnet direkt, Kauf/Wiederherstellung lassen sich lokal simulieren, und in **Einstellungen → Developer Preview** gibt es einen direkten Pro-Schalter).
- **Mit API-Key & Play Console:** Lädt dynamisch die Pakete `$rc_annual` und `$rc_monthly` (Entitlement `pro`) aus deinem Default Offering.
- **F-Droid- & IzzyOnDroid-Edition (`-PfossBuild=true`):** Baut komplett ohne RevenueCat, ohne Google Play Billing, ohne Coil/OkHttp und ohne `INTERNET`-Berechtigung (`./gradlew assembleRelease -PfossBuild=true`) und bietet eine kostenlose, dauerhafte Offline-Einmal-Freischaltung direkt auf dem Gerät. Siehe [docs/FDROID_RELEASE.md](docs/FDROID_RELEASE.md).
- Optional kann `-PproFeatures=true` bei lokalen Gradle-Builds alle Pro-Funktionen direkt freischalten.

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
REVENUECAT_ANDROID_API_KEY=goog_...
```

Für automatische, signierte Releases in GitHub Actions (`release.yml`) lege folgende **Repository Secrets** an:

- `KEYSTORE_BASE64` — Base64-codierte `.jks`-Keystore-Datei (z. B. `base64 -w 0 upload.jks`)
- `STORE_PASSWORD` — Passwort des Keystores
- `KEY_ALIAS` — Alias des Schlüssels (optional, Standard: `upload`)
- `KEY_PASSWORD` — Passwort des Schlüssels
- `REVENUECAT_ANDROID_API_KEY` — Öffentlicher RevenueCat Android SDK Key

Sind die Keystore-Secrets noch nicht hinterlegt, erstellt der Workflow automatisch eine Debug-APK (`SonnenPlatz-<tag>-debug.apk`) als Fallback.

## Unterstützung

Wenn dir **SonnenPlatz** hilft und du die Weiterentwicklung freiwillig unterstützen möchtest:

- [Buy Me a Coffee – tukori](https://buymeacoffee.com/tukori)

## Projektinformationen

- [Changelog](CHANGELOG.md)
- [Datenschutzerklärung (DE/EN)](PRIVACY.md)
- [Nutzungsbedingungen (DE/EN)](TERMS.md)
- [GitHub Release & F-Droid-Checkliste](docs/FDROID_RELEASE.md)
- [Google Play Store Checkliste](docs/PLAY_STORE_CHECKLIST.md)
- [Community-Launch-Texte](docs/LAUNCH_POSTS.md)
- [Mitwirken](CONTRIBUTING.md)
- [Roadmap](ROADMAP.md)
- [Bekannte Grenzen](KNOWN_LIMITATIONS.md)
